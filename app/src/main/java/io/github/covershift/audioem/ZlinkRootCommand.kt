package io.github.covershift.audioem

/**
 * Fixed command for an explicitly authorized, already-rooted owner device.
 * NO input substitution, arbitrary shell UI, su bypass, writes, setprop, CAN,
 * network, or vendor IPC. Only btopt logcat and the newest existing native log.
 * Independent toybox timeouts bound both reads even if the app's su wrapper exits.
 */
internal object ZlinkRootCommand {
    val script = """
        uid=§(/system/bin/id -u 2>/dev/null)
        if [ "§uid" != "0" ]; then
            printf 'AUDIOEM_ROOT:DENIED\n'
            exit 21
        fi
        printf 'AUDIOEM_ROOT:GRANTED\n'
        case "§(/system/bin/getprop persist.zj.closelog)" in
            true) printf 'AUDIOEM_LOG_CLOSED:TRUE\n' ;;
            false) printf 'AUDIOEM_LOG_CLOSED:FALSE\n' ;;
            '') printf 'AUDIOEM_LOG_CLOSED:UNSET\n' ;;
            *) printf 'AUDIOEM_LOG_CLOSED:OTHER\n' ;;
        esac
        latest=''
        newest=0
        for f in /sdcard/zlinklog/zlink_log-[1-9].txt; do
            [ -f "§f" ] && [ ! -L "§f" ] || continue
            t=§(/system/bin/toybox stat -c %Y "§f" 2>/dev/null)
            case "§t" in ''|*[!0-9]*) continue ;; esac
            if [ "§t" -ge "§newest" ]; then latest="§f"; newest="§t"; fi
        done
        if [ -n "§latest" ]; then
            printf 'AUDIOEM_FILE:FOUND\n'
            /system/bin/toybox timeout 120 /system/bin/toybox tail -n 0 -f "§latest" 2>/dev/null |
                while IFS= read -r line; do
                    case "§line" in
                        *MediaItemTitle:*|*MediaItemArtist:*|*MediaItemAlbumTitle:*)
                            printf 'AUDIOEM_FILE_LINE:%s\n' "§line" ;;
                    esac
                done &
        else
            printf 'AUDIOEM_FILE:ABSENT\n'
        fi
        /system/bin/toybox timeout 120 /system/bin/logcat -b main -T 1 -v threadtime -v epoch 'btopt:D' '*:S'
        wait
    """.trimIndent().replace('§', '$')
}
