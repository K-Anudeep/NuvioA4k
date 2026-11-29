package com.nuvio.app.features.player

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import com.sun.jna.Memory
import com.sun.jna.Pointer
import com.sun.jna.ptr.IntByReference
import com.sun.jna.ptr.PointerByReference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.ImageInfo
import org.lwjgl.BufferUtils
import org.lwjgl.glfw.GLFW
import org.lwjgl.opengl.GL
import org.lwjgl.opengl.GL11
import org.lwjgl.opengl.GL12
import org.lwjgl.opengl.GL15
import org.lwjgl.opengl.GL21
import org.lwjgl.opengl.GL30
import org.lwjgl.system.MemoryUtil
import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

internal data class DesktopVideoFrame(
    val bitmap: ImageBitmap,
    val width: Int,
    val height: Int,
    val frameId: Long,
)

internal class DesktopMpvRenderer(
    private val mpvHandle: Pointer,
    initialWidth: Int = 1280,
    initialHeight: Int = 720,
) {
    private class FrameSlot(
        val width: Int,
        val height: Int,
        val info: ImageInfo,
        val bytes: ByteArray,
        val bitmap: Bitmap,
        val imageBitmap: ImageBitmap,
    )

    private val _frameBitmap = MutableStateFlow<DesktopVideoFrame?>(null)
    val frameBitmap: StateFlow<DesktopVideoFrame?> = _frameBitmap.asStateFlow()

    private val slotsLock = Any()
    private val frameSlots = arrayOfNulls<FrameSlot>(3)
    private var slotIndex = 0
    private var frameCounter = 0L

    private val _usingSoftwareFallback = MutableStateFlow(false)
    val usingSoftwareFallback: StateFlow<Boolean> = _usingSoftwareFallback.asStateFlow()

    private val running = AtomicBoolean(false)
    private val frameNeeded = AtomicBoolean(false)
    private val wakeLock = ReentrantLock()
    private val wakeCondition = wakeLock.newCondition()

    @Volatile
    private var targetWidth: Int = initialWidth.coerceIn(64, 3840)

    @Volatile
    private var targetHeight: Int = initialHeight.coerceIn(64, 2160)

    private var renderThread: Thread? = null

    // Keep strong references to JNA callbacks for the lifetime of the render context.
    private var procAddressCallback: MpvGetProcAddressFn? = null
    private var updateCallback: MpvRenderUpdateFn? = null

    fun setViewportSize(width: Int, height: Int) {
        val w = width.coerceIn(64, 3840)
        val h = height.coerceIn(64, 2160)
        if (w != targetWidth || h != targetHeight) {
            targetWidth = w
            targetHeight = h
            signalFrameNeeded()
        }
    }

    fun start() {
        if (!running.compareAndSet(false, true)) return
        renderThread = Thread({ runRenderLoop() }, "Nuvio-libmpv-render").apply {
            isDaemon = true
            start()
        }
    }

    fun stop() {
        if (!running.compareAndSet(true, false)) return
        signalFrameNeeded()
        renderThread?.join(2_000L)
        renderThread = null
    }

    private fun signalFrameNeeded() {
        frameNeeded.set(true)
        wakeLock.withLock {
            wakeCondition.signalAll()
        }
    }

    private fun runRenderLoop() {
        var glfwWindow = MemoryUtil.NULL
        var fboId = 0
        var texId = 0
        var fboW = 0
        var fboH = 0
        val pboIds = IntArray(2)
        var pboIndex = 0
        var pboPrimed = false
        var fboStruct: MpvOpenGlFbo? = null
        var flipY: IntByReference? = null
        var glRenderParams: MpvRenderParamArray? = null
        var renderCtx: Pointer? = null
        var isOpenGl = false

        try {
            val glInit = initOpenGlWindowAndContext()
            if (glInit != null) {
                glfwWindow = glInit
                renderCtx = createOpenGlRenderContext()
                if (renderCtx != null) {
                    isOpenGl = true
                    _usingSoftwareFallback.value = false
                }
            }

            if (renderCtx == null) {
                // Clean up GLFW if GL render context creation failed, then fall back to SW renderer.
                if (glfwWindow != MemoryUtil.NULL) {
                    GLFW.glfwMakeContextCurrent(MemoryUtil.NULL)
                    GLFW.glfwDestroyWindow(glfwWindow)
                    glfwWindow = MemoryUtil.NULL
                }
                _usingSoftwareFallback.value = true
                renderCtx = createSoftwareRenderContext()
            }

            if (renderCtx == null) return

            val updateCb = object : MpvRenderUpdateFn {
                override fun invoke(cbCtx: Pointer?) {
                    signalFrameNeeded()
                }
            }
            updateCallback = updateCb
            LibMpv.native().mpv_render_context_set_update_callback(renderCtx, updateCb, null)

            var swMemory: Memory? = null
            var swSizeMem: Memory? = null
            var swFormatMem: Memory? = null

            while (running.get()) {
                wakeLock.withLock {
                    if (!frameNeeded.get() && running.get()) {
                        wakeCondition.await(50, java.util.concurrent.TimeUnit.MILLISECONDS)
                    }
                }
                if (!running.get()) break

                frameNeeded.set(false)
                val flags = LibMpv.native().mpv_render_context_update(renderCtx)
                if ((flags and LibMpv.MPV_RENDER_UPDATE_FRAME) == 0L) continue

                val w = targetWidth
                val h = targetHeight

                if (isOpenGl) {
                    if (w != fboW || h != fboH || fboId == 0) {
                        if (pboIds[0] != 0 || pboIds[1] != 0) {
                            GL15.glDeleteBuffers(pboIds)
                            pboIds[0] = 0
                            pboIds[1] = 0
                        }
                        if (fboId != 0) GL30.glDeleteFramebuffers(fboId)
                        if (texId != 0) GL11.glDeleteTextures(texId)

                        texId = GL11.glGenTextures()
                        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texId)
                        GL11.glTexImage2D(
                            GL11.GL_TEXTURE_2D,
                            0,
                            GL11.GL_RGBA8,
                            w,
                            h,
                            0,
                            GL12.GL_BGRA,
                            GL11.GL_UNSIGNED_BYTE,
                            MemoryUtil.NULL,
                        )
                        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR)
                        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR)

                        fboId = GL30.glGenFramebuffers()
                        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fboId)
                        GL30.glFramebufferTexture2D(
                            GL30.GL_FRAMEBUFFER,
                            GL30.GL_COLOR_ATTACHMENT0,
                            GL11.GL_TEXTURE_2D,
                            texId,
                            0,
                        )
                        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0)

                        GL15.glGenBuffers(pboIds)
                        val pboByteSize = w.toLong() * h.toLong() * 4L
                        for (id in pboIds) {
                            GL15.glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, id)
                            GL15.glBufferData(GL21.GL_PIXEL_PACK_BUFFER, pboByteSize, GL15.GL_STREAM_READ)
                        }
                        GL15.glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, 0)
                        pboIndex = 0
                        pboPrimed = false

                        fboW = w
                        fboH = h

                        val nextFboStruct = MpvOpenGlFbo().apply {
                            fbo = fboId
                            this.w = w
                            this.h = h
                            internal_format = GL11.GL_RGBA8
                            write()
                        }
                        val nextFlipY = IntByReference(0)
                        fboStruct = nextFboStruct
                        flipY = nextFlipY
                        glRenderParams = LibMpv.buildParamArray(
                            listOf(
                                LibMpv.MPV_RENDER_PARAM_OPENGL_FBO to nextFboStruct.pointer,
                                LibMpv.MPV_RENDER_PARAM_FLIP_Y to nextFlipY.pointer,
                            ),
                        )
                    }

                    val params = glRenderParams ?: continue
                    val rc = LibMpv.native().mpv_render_context_render(renderCtx, params.pointer)
                    if (rc >= 0) {
                        GL15.glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, pboIds[pboIndex])
                        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fboId)
                        GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 4)
                        GL11.glPixelStorei(GL11.GL_PACK_ROW_LENGTH, 0)
                        GL11.glPixelStorei(GL11.GL_PACK_SKIP_ROWS, 0)
                        GL11.glPixelStorei(GL11.GL_PACK_SKIP_PIXELS, 0)
                        GL11.glReadPixels(0, 0, w, h, GL12.GL_BGRA, GL11.GL_UNSIGNED_BYTE, 0L)
                        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0)

                        val readIdx = if (pboPrimed) 1 - pboIndex else pboIndex
                        if (readIdx != pboIndex) {
                            GL15.glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, pboIds[readIdx])
                        }
                        val mapped = GL15.glMapBuffer(GL21.GL_PIXEL_PACK_BUFFER, GL15.GL_READ_ONLY)
                        if (mapped != null) {
                            val slot = acquireSlot(w, h)
                            mapped.rewind()
                            mapped.get(slot.bytes)
                            GL15.glUnmapBuffer(GL21.GL_PIXEL_PACK_BUFFER)
                            GL15.glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, 0)
                            publishSlot(slot)
                        } else {
                            GL15.glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, 0)
                        }
                        pboPrimed = true
                        pboIndex = 1 - pboIndex
                    }
                } else {
                    val requiredSize = w.toLong() * h.toLong() * 4L
                    if (swMemory == null || swMemory.size() != requiredSize) {
                        swMemory = Memory(requiredSize)
                    }
                    if (swSizeMem == null) {
                        swSizeMem = Memory(8L)
                    }
                    swSizeMem.setInt(0L, w)
                    swSizeMem.setInt(4L, h)
                    if (swFormatMem == null) {
                        swFormatMem = LibMpv.allocUtf8String("bgra")
                    }
                    val stridePtr = Pointer.createConstant(w.toLong() * 4L)
                    val renderParams = LibMpv.buildParamArray(
                        listOf(
                            LibMpv.MPV_RENDER_PARAM_SW_SIZE to swSizeMem,
                            LibMpv.MPV_RENDER_PARAM_SW_FORMAT to swFormatMem,
                            LibMpv.MPV_RENDER_PARAM_SW_STRIDE to stridePtr,
                            LibMpv.MPV_RENDER_PARAM_SW_POINTER to swMemory,
                        ),
                    )
                    val rc = LibMpv.native().mpv_render_context_render(renderCtx, renderParams.pointer)
                    if (rc >= 0) {
                        val slot = acquireSlot(w, h)
                        swMemory.read(0L, slot.bytes, 0, slot.bytes.size)
                        publishSlot(slot)
                    }
                }
            }
        } finally {
            _frameBitmap.value = null
            fboStruct = null
            flipY = null
            glRenderParams = null
            releaseAllSlots()
            renderCtx?.let { ctx ->
                runCatching {
                    LibMpv.native().mpv_render_context_set_update_callback(ctx, null, null)
                    LibMpv.native().mpv_render_context_free(ctx)
                }
            }
            if (isOpenGl) {
                runCatching {
                    if (pboIds[0] != 0 || pboIds[1] != 0) GL15.glDeleteBuffers(pboIds)
                    if (fboId != 0) GL30.glDeleteFramebuffers(fboId)
                    if (texId != 0) GL11.glDeleteTextures(texId)
                }
            }
            if (glfwWindow != MemoryUtil.NULL) {
                runCatching {
                    GLFW.glfwMakeContextCurrent(MemoryUtil.NULL)
                    GLFW.glfwDestroyWindow(glfwWindow)
                }
            }
            procAddressCallback = null
            updateCallback = null
        }
    }

    private fun initOpenGlWindowAndContext(): Long? = runCatching {
        if (!GLFW.glfwInit()) return null
        GLFW.glfwDefaultWindowHints()
        GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE, GLFW.GLFW_FALSE)
        GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MAJOR, 3)
        GLFW.glfwWindowHint(GLFW.GLFW_CONTEXT_VERSION_MINOR, 3)
        GLFW.glfwWindowHint(GLFW.GLFW_OPENGL_PROFILE, GLFW.GLFW_OPENGL_CORE_PROFILE)

        val window = GLFW.glfwCreateWindow(1, 1, "Nuvio-libmpv-offscreen", MemoryUtil.NULL, MemoryUtil.NULL)
        if (window == MemoryUtil.NULL) return null
        GLFW.glfwMakeContextCurrent(window)
        GL.createCapabilities()
        window
    }.getOrNull()

    private fun createOpenGlRenderContext(): Pointer? = runCatching {
        val getProcAddress = object : MpvGetProcAddressFn {
            override fun invoke(ctx: Pointer?, name: String): Pointer? {
                val addr = GLFW.glfwGetProcAddress(name)
                return if (addr != 0L) Pointer.createConstant(addr) else null
            }
        }
        procAddressCallback = getProcAddress

        val apiType = LibMpv.allocUtf8String(LibMpv.MPV_RENDER_API_TYPE_OPENGL)
        val initParams = MpvOpenGlInitParams().apply {
            this.get_proc_address = getProcAddress
            this.get_proc_address_ctx = null
            write()
        }
        val params = LibMpv.buildParamArray(
            listOf(
                LibMpv.MPV_RENDER_PARAM_API_TYPE to apiType,
                LibMpv.MPV_RENDER_PARAM_OPENGL_INIT_PARAMS to initParams.pointer,
            ),
        )
        val outPtr = PointerByReference()
        val rc = LibMpv.native().mpv_render_context_create(outPtr, mpvHandle, params.pointer)
        if (rc < 0) null else outPtr.value
    }.getOrNull()

    private fun createSoftwareRenderContext(): Pointer? = runCatching {
        val apiType = LibMpv.allocUtf8String(LibMpv.MPV_RENDER_API_TYPE_SW)
        val params = LibMpv.buildParamArray(
            listOf(
                LibMpv.MPV_RENDER_PARAM_API_TYPE to apiType,
            ),
        )
        val outPtr = PointerByReference()
        val rc = LibMpv.native().mpv_render_context_create(outPtr, mpvHandle, params.pointer)
        if (rc < 0) null else outPtr.value
    }.getOrNull()

    private fun acquireSlot(width: Int, height: Int): FrameSlot = synchronized(slotsLock) {
        val idx = slotIndex
        slotIndex = (slotIndex + 1) % frameSlots.size
        val existing = frameSlots[idx]
        if (existing != null && existing.width == width && existing.height == height) {
            return@synchronized existing
        }
        existing?.let { runCatching { it.bitmap.close() } }
        val info = ImageInfo(width, height, ColorType.BGRA_8888, ColorAlphaType.OPAQUE)
        val bitmap = Bitmap()
        bitmap.allocPixels(info)
        val bytes = ByteArray(width * height * 4)
        bitmap.installPixels(info, bytes, width * 4)
        val created = FrameSlot(
            width = width,
            height = height,
            info = info,
            bytes = bytes,
            bitmap = bitmap,
            imageBitmap = bitmap.asComposeImageBitmap(),
        )
        frameSlots[idx] = created
        created
    }

    private fun publishSlot(slot: FrameSlot) {
        slot.bitmap.installPixels(slot.info, slot.bytes, slot.width * 4)
        _frameBitmap.value = DesktopVideoFrame(
            bitmap = slot.imageBitmap,
            width = slot.width,
            height = slot.height,
            frameId = ++frameCounter,
        )
    }

    private fun releaseAllSlots() = synchronized(slotsLock) {
        for (i in frameSlots.indices) {
            frameSlots[i]?.let { runCatching { it.bitmap.close() } }
            frameSlots[i] = null
        }
    }
}
