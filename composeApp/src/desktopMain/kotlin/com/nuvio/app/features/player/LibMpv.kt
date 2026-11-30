package com.nuvio.app.features.player

import com.nuvio.app.core.storage.DesktopAppPaths
import com.sun.jna.Callback
import com.sun.jna.Library
import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.StringArray
import com.sun.jna.Structure
import com.sun.jna.ptr.IntByReference
import com.sun.jna.ptr.PointerByReference

internal interface MpvGetProcAddressFn : Callback {
    fun invoke(ctx: Pointer?, name: String): Pointer?
}

internal interface MpvRenderUpdateFn : Callback {
    fun invoke(cbCtx: Pointer?)
}

@Structure.FieldOrder("event_id", "error", "reply_userdata", "data")
internal open class MpvEvent : Structure() {
    @JvmField var event_id: Int = 0
    @JvmField var error: Int = 0
    @JvmField var reply_userdata: Long = 0L
    @JvmField var data: Pointer? = null

    class ByReference : MpvEvent(), Structure.ByReference
}

@Structure.FieldOrder("reason", "error", "playlist_entry_id")
internal open class MpvEventEndFile : Structure {
    constructor() : super()
    constructor(p: Pointer) : super(p) { read() }

    @JvmField var reason: Int = 0
    @JvmField var error: Int = 0
    @JvmField var playlist_entry_id: Long = 0L
}

@Structure.FieldOrder("type", "data")
internal open class MpvRenderParam : Structure() {
    @JvmField var type: Int = 0
    @JvmField var data: Pointer? = null
}

internal class MpvRenderParamArray(
    val pointer: Pointer,
    @Suppress("unused")
    private val backing: Array<MpvRenderParam>,
)

@Structure.FieldOrder("get_proc_address", "get_proc_address_ctx")
internal open class MpvOpenGlInitParams : Structure() {
    @JvmField var get_proc_address: MpvGetProcAddressFn? = null
    @JvmField var get_proc_address_ctx: Pointer? = null
}

@Structure.FieldOrder("fbo", "w", "h", "internal_format")
internal open class MpvOpenGlFbo : Structure() {
    @JvmField var fbo: Int = 0
    @JvmField var w: Int = 0
    @JvmField var h: Int = 0
    @JvmField var internal_format: Int = 0
}

internal interface LibMpvNative : Library {
    fun mpv_create(): Pointer?
    fun mpv_initialize(ctx: Pointer): Int
    fun mpv_terminate_destroy(ctx: Pointer)
    fun mpv_set_option_string(ctx: Pointer, name: String, data: String): Int
    fun mpv_set_property_string(ctx: Pointer, name: String, data: String): Int
    fun mpv_get_property_string(ctx: Pointer, name: String): Pointer?
    fun mpv_command(ctx: Pointer, args: StringArray): Int
    fun mpv_wait_event(ctx: Pointer, timeout: Double): MpvEvent.ByReference?
    fun mpv_wakeup(ctx: Pointer)
    fun mpv_free(data: Pointer)
    fun mpv_error_string(error: Int): String

    fun mpv_render_context_create(res: PointerByReference, mpv: Pointer, params: Pointer): Int
    fun mpv_render_context_set_update_callback(ctx: Pointer, callback: MpvRenderUpdateFn?, callbackCtx: Pointer?)
    fun mpv_render_context_update(ctx: Pointer): Long
    fun mpv_render_context_render(ctx: Pointer, params: Pointer): Int
    fun mpv_render_context_free(ctx: Pointer)
}

internal object LibMpv {
    const val MPV_EVENT_NONE = 0
    const val MPV_EVENT_SHUTDOWN = 1
    const val MPV_EVENT_LOG_MESSAGE = 2
    const val MPV_EVENT_START_FILE = 6
    const val MPV_EVENT_END_FILE = 7
    const val MPV_EVENT_FILE_LOADED = 8
    const val MPV_EVENT_SEEK = 20
    const val MPV_EVENT_PLAYBACK_RESTART = 21
    const val MPV_EVENT_PROPERTY_CHANGE = 22

    const val MPV_END_FILE_REASON_EOF = 0
    const val MPV_END_FILE_REASON_STOP = 2
    const val MPV_END_FILE_REASON_QUIT = 3
    const val MPV_END_FILE_REASON_ERROR = 4
    const val MPV_END_FILE_REASON_REDIRECT = 5

    const val MPV_RENDER_API_TYPE_OPENGL = "opengl"
    const val MPV_RENDER_API_TYPE_SW = "sw"

    const val MPV_RENDER_PARAM_INVALID = 0
    const val MPV_RENDER_PARAM_API_TYPE = 1
    const val MPV_RENDER_PARAM_OPENGL_INIT_PARAMS = 2
    const val MPV_RENDER_PARAM_OPENGL_FBO = 3
    const val MPV_RENDER_PARAM_FLIP_Y = 4
    const val MPV_RENDER_PARAM_SW_SIZE = 17
    const val MPV_RENDER_PARAM_SW_FORMAT = 18
    const val MPV_RENDER_PARAM_SW_STRIDE = 19
    const val MPV_RENDER_PARAM_SW_POINTER = 20

    const val MPV_RENDER_UPDATE_FRAME = 1L

    private val loadResult: Result<LibMpvNative> by lazy {
        val candidates = if (DesktopAppPaths.isWindows) {
            buildList {
                if (DesktopAppPaths.libmpvDll.isFile) add(DesktopAppPaths.libmpvDll.absolutePath)
                add("mpv-2")
            }
        } else {
            buildList {
                add("mpv")
                add("libmpv.so.2")
                add("libmpv.so")
                if (DesktopAppPaths.libmpvLib.isFile) add(DesktopAppPaths.libmpvLib.absolutePath)
            }
        }
        var lastError: Throwable? = null
        var loaded: LibMpvNative? = null
        for (name in candidates) {
            val attempt = runCatching { Native.load(name, LibMpvNative::class.java) }
            if (attempt.isSuccess) {
                loaded = attempt.getOrNull()
                break
            }
            lastError = attempt.exceptionOrNull()
        }
        if (loaded != null) {
            Result.success(loaded)
        } else {
            Result.failure(lastError ?: UnsatisfiedLinkError("Unable to load libmpv"))
        }
    }

    val isAvailable: Boolean get() = loadResult.isSuccess

    val loadError: Throwable? get() = loadResult.exceptionOrNull()

    fun native(): LibMpvNative = loadResult.getOrThrow()

    fun getPropertyString(mpv: Pointer, name: String): String? {
        val lib = native()
        val ptr = lib.mpv_get_property_string(mpv, name) ?: return null
        return try {
            ptr.getString(0, "UTF-8")
        } finally {
            lib.mpv_free(ptr)
        }
    }

    fun setPropertyString(mpv: Pointer, name: String, value: String): Int =
        native().mpv_set_property_string(mpv, name, value)

    fun setOptionString(mpv: Pointer, name: String, value: String): Int =
        native().mpv_set_option_string(mpv, name, value)

    fun command(mpv: Pointer, vararg args: String): Int =
        native().mpv_command(mpv, StringArray(args))

    fun errorString(code: Int): String =
        runCatching { native().mpv_error_string(code) }.getOrDefault("mpv error $code")

    fun buildParamArray(entries: List<Pair<Int, Pointer?>>): MpvRenderParamArray {
        val base = MpvRenderParam()
        @Suppress("UNCHECKED_CAST")
        val arr = base.toArray(entries.size + 1) as Array<MpvRenderParam>
        entries.forEachIndexed { index, (type, data) ->
            arr[index].type = type
            arr[index].data = data
            arr[index].write()
        }
        arr[entries.size].type = MPV_RENDER_PARAM_INVALID
        arr[entries.size].data = null
        arr[entries.size].write()
        return MpvRenderParamArray(arr[0].pointer, arr)
    }

    fun allocUtf8String(value: String): Memory {
        val bytes = value.toByteArray(Charsets.UTF_8)
        return Memory(bytes.size.toLong() + 1L).apply {
            write(0L, bytes, 0, bytes.size)
            setByte(bytes.size.toLong(), 0)
        }
    }
}
