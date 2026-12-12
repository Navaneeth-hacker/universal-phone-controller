// touchport-receiver-win.c: Windows receiver for Universal Phone Controller (TouchPort).
// Turns TouchPort phone packets (USB ADB TCP 127.0.0.1:47800 or Wi-Fi UDP 0.0.0.0:47800)
// into native Windows keyboard and mouse input via Win32 SendInput().

#define WIN32_LEAN_AND_MEAN
#include <winsock2.h>
#include <ws2tcpip.h>
#include <windows.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#ifdef _MSC_VER
#pragma comment(lib, "ws2_32.lib")
#pragma comment(lib, "user32.lib")
#endif

#define PORT 47800
#define PKT_SIZE 32
#define REPLY_SIZE 64
#define PROTO_VERSION 1
#define RELEASE_TIMEOUT_MS 500
#define ADB_RETRY_MS 3000

enum { T_STATE = 1, T_DISCOVER = 2, T_DISCOVER_REPLY = 3, T_BYE = 4, T_PING = 5, T_PONG = 6, T_KEY_TAP = 7 };

// Linux evdev codes for keys in KEYMAP (matches Keys.kt bit order).
enum {
    EV_KEY_ESC = 1, EV_KEY_1 = 2, EV_KEY_2 = 3, EV_KEY_3 = 4, EV_KEY_4 = 5, EV_KEY_5 = 6,
    EV_KEY_6 = 7, EV_KEY_7 = 8, EV_KEY_8 = 9, EV_KEY_9 = 10, EV_KEY_0 = 11,
    EV_KEY_MINUS = 12, EV_KEY_EQUAL = 13, EV_KEY_BACKSPACE = 14, EV_KEY_TAB = 15,
    EV_KEY_Q = 16, EV_KEY_W = 17, EV_KEY_E = 18, EV_KEY_R = 19, EV_KEY_T = 20,
    EV_KEY_Y = 21, EV_KEY_U = 22, EV_KEY_I = 23, EV_KEY_O = 24, EV_KEY_P = 25,
    EV_KEY_LEFTBRACE = 26, EV_KEY_RIGHTBRACE = 27, EV_KEY_ENTER = 28, EV_KEY_LEFTCTRL = 29,
    EV_KEY_A = 30, EV_KEY_S = 31, EV_KEY_D = 32, EV_KEY_F = 33, EV_KEY_G = 34,
    EV_KEY_H = 35, EV_KEY_J = 36, EV_KEY_K = 37, EV_KEY_L = 38, EV_KEY_SEMICOLON = 39,
    EV_KEY_APOSTROPHE = 40, EV_KEY_GRAVE = 41, EV_KEY_LEFTSHIFT = 42, EV_KEY_BACKSLASH = 43,
    EV_KEY_Z = 44, EV_KEY_X = 45, EV_KEY_C = 46, EV_KEY_V = 47, EV_KEY_B = 48,
    EV_KEY_N = 49, EV_KEY_M = 50, EV_KEY_COMMA = 51, EV_KEY_DOT = 52, EV_KEY_SLASH = 53,
    EV_KEY_LEFTALT = 56, EV_KEY_SPACE = 57, EV_KEY_CAPSLOCK = 58,
    EV_KEY_F1 = 59, EV_KEY_F2 = 60, EV_KEY_F3 = 61, EV_KEY_F4 = 62, EV_KEY_F5 = 63,
    EV_KEY_F6 = 64, EV_KEY_F7 = 65, EV_KEY_F8 = 66, EV_KEY_F9 = 67, EV_KEY_F10 = 68,
    EV_KEY_F11 = 87, EV_KEY_F12 = 88,
    EV_KEY_HOME = 102, EV_KEY_UP = 103, EV_KEY_LEFT = 105, EV_KEY_RIGHT = 106,
    EV_KEY_END = 107, EV_KEY_DOWN = 108, EV_KEY_DELETE = 111,
    EV_BTN_LEFT = 0x110, EV_BTN_RIGHT = 0x111, EV_BTN_MIDDLE = 0x112,
    EV_BTN_SIDE = 0x113, EV_BTN_EXTRA = 0x114
};

static const int KEYMAP[64] = {
    [0] = EV_KEY_W,         [1] = EV_KEY_A,          [2] = EV_KEY_S,          [3] = EV_KEY_D,
    [4] = EV_KEY_SPACE,     [5] = EV_KEY_LEFTSHIFT,  [6] = EV_KEY_LEFTCTRL,   [7] = EV_KEY_C,
    [8] = EV_KEY_E,         [9] = EV_KEY_F,          [10] = EV_KEY_Q,         [11] = EV_KEY_R,
    [12] = EV_KEY_V,        [13] = EV_KEY_G,         [14] = EV_KEY_H,         [15] = EV_KEY_T,
    [16] = EV_KEY_B,        [17] = EV_KEY_Z,         [18] = EV_KEY_TAB,       [19] = EV_KEY_ESC,
    [20] = EV_KEY_1,        [21] = EV_KEY_2,         [22] = EV_KEY_3,         [23] = EV_KEY_4,
    [24] = EV_KEY_5,        [25] = EV_KEY_J,         [26] = EV_KEY_K,         [27] = EV_KEY_P,
    [28] = EV_KEY_M,        [29] = EV_KEY_X,         [30] = EV_KEY_ENTER,     [31] = EV_KEY_LEFTALT,
    [32] = EV_BTN_LEFT,     [33] = EV_BTN_RIGHT,     [34] = EV_BTN_MIDDLE,    [35] = EV_BTN_SIDE,
    [36] = EV_BTN_EXTRA,    [37] = EV_KEY_N,         [38] = EV_KEY_Y,         [39] = EV_KEY_U,
    [40] = EV_KEY_I,        [41] = EV_KEY_O,         [42] = EV_KEY_L,         [43] = EV_KEY_6,
    [44] = EV_KEY_7,        [45] = EV_KEY_8,         [46] = EV_KEY_9,         [47] = EV_KEY_0,
    [48] = EV_KEY_CAPSLOCK, [49] = EV_KEY_BACKSPACE, [50] = EV_KEY_GRAVE,     [51] = EV_KEY_UP,
    [52] = EV_KEY_DOWN,     [53] = EV_KEY_LEFT,      [54] = EV_KEY_RIGHT,     [55] = EV_KEY_F1,
    [56] = EV_KEY_F2,       [57] = EV_KEY_F3,        [58] = EV_KEY_F4,        [59] = EV_KEY_F5,
    [60] = EV_KEY_F6,       [61] = EV_KEY_F7,        [62] = EV_KEY_F8,        [63] = EV_KEY_F9,
};

static volatile BOOL running = TRUE;
static uint32_t session = 0;
static uint32_t last_seq = 0;
static uint32_t last_tap_seq = 0;
static uint64_t held = 0;
static int32_t last_mx = 0, last_my = 0, last_wheel = 0;
static uint64_t last_rx_ms = 0;
static char peer_desc[64];

static uint64_t now_ms(void) { return GetTickCount64(); }
static uint32_t rd32(const uint8_t *p) { return p[0] | p[1] << 8 | p[2] << 16 | (uint32_t)p[3] << 24; }
static uint64_t rd64(const uint8_t *p) { return rd32(p) | (uint64_t)rd32(p + 4) << 32; }
static int is_mouse_code(int code) { return code >= EV_BTN_LEFT && code <= EV_BTN_EXTRA; }

static int evdev_to_win_scan(int code, WORD *scan, WORD *vk, DWORD *ext) {
    *ext = 0;
    *vk = 0;
    if (code >= 1 && code <= 88) {
        *scan = (WORD)code;
        *vk = (WORD)MapVirtualKeyA((UINT)code, MAPVK_VSC_TO_VK_EX);
        return 1;
    }
    switch (code) {
    case EV_KEY_HOME:   *scan = 0x47; *vk = VK_HOME;   *ext = KEYEVENTF_EXTENDEDKEY; return 1;
    case EV_KEY_UP:     *scan = 0x48; *vk = VK_UP;     *ext = KEYEVENTF_EXTENDEDKEY; return 1;
    case EV_KEY_LEFT:   *scan = 0x4B; *vk = VK_LEFT;   *ext = KEYEVENTF_EXTENDEDKEY; return 1;
    case EV_KEY_RIGHT:  *scan = 0x4D; *vk = VK_RIGHT;  *ext = KEYEVENTF_EXTENDEDKEY; return 1;
    case EV_KEY_END:    *scan = 0x4F; *vk = VK_END;    *ext = KEYEVENTF_EXTENDEDKEY; return 1;
    case EV_KEY_DOWN:   *scan = 0x50; *vk = VK_DOWN;   *ext = KEYEVENTF_EXTENDEDKEY; return 1;
    case EV_KEY_DELETE: *scan = 0x53; *vk = VK_DELETE; *ext = KEYEVENTF_EXTENDEDKEY; return 1;
    default: return 0;
    }
}

static void emit_key(int code, int down) {
    WORD scan = 0, vk = 0;
    DWORD ext = 0;
    if (!evdev_to_win_scan(code, &scan, &vk, &ext)) return;
    INPUT in = {0};
    in.type = INPUT_KEYBOARD;
    in.ki.wVk = vk;
    in.ki.wScan = scan;
    in.ki.dwFlags = KEYEVENTF_SCANCODE | ext | (down ? 0 : KEYEVENTF_KEYUP);
    SendInput(1, &in, sizeof in);
}

static void emit_mouse_btn(int code, int down) {
    INPUT in = {0};
    in.type = INPUT_MOUSE;
    switch (code) {
    case EV_BTN_LEFT:   in.mi.dwFlags = down ? MOUSEEVENTF_LEFTDOWN : MOUSEEVENTF_LEFTUP; break;
    case EV_BTN_RIGHT:  in.mi.dwFlags = down ? MOUSEEVENTF_RIGHTDOWN : MOUSEEVENTF_RIGHTUP; break;
    case EV_BTN_MIDDLE: in.mi.dwFlags = down ? MOUSEEVENTF_MIDDLEDOWN : MOUSEEVENTF_MIDDLEUP; break;
    case EV_BTN_SIDE:   in.mi.dwFlags = down ? MOUSEEVENTF_XDOWN : MOUSEEVENTF_XUP; in.mi.mouseData = XBUTTON1; break;
    case EV_BTN_EXTRA:  in.mi.dwFlags = down ? MOUSEEVENTF_XDOWN : MOUSEEVENTF_XUP; in.mi.mouseData = XBUTTON2; break;
    default: return;
    }
    SendInput(1, &in, sizeof in);
}

static void emit_mouse_rel(int32_t dx, int32_t dy, int32_t dw) {
    if (dx || dy) {
        INPUT in = {0};
        in.type = INPUT_MOUSE;
        in.mi.dx = dx;
        in.mi.dy = dy;
        in.mi.dwFlags = MOUSEEVENTF_MOVE;
        SendInput(1, &in, sizeof in);
    }
    if (dw) {
        INPUT in = {0};
        in.type = INPUT_MOUSE;
        in.mi.mouseData = (DWORD)(dw * WHEEL_DELTA);
        in.mi.dwFlags = MOUSEEVENTF_WHEEL;
        SendInput(1, &in, sizeof in);
    }
}

static void set_keys(uint64_t want) {
    uint64_t diff = want ^ held;
    for (int i = 0; diff && i < 64; i++) {
        if (!(diff >> i & 1)) continue;
        diff &= ~(1ULL << i);
        int code = KEYMAP[i];
        if (!code) continue;
        int down = (int)(want >> i & 1);
        if (is_mouse_code(code)) emit_mouse_btn(code, down);
        else emit_key(code, down);
    }
    held = want;
}

static void release_all(void) {
    if (held) set_keys(0);
}

static void end_session(const char *why) {
    release_all();
    if (session) {
        printf("disconnected (%s): %s\n", why, peer_desc);
        fflush(stdout);
    }
    session = 0;
}

static void apply_state(const uint8_t *p, const char *from) {
    uint32_t seq = rd32(p + 4);
    uint64_t buttons = rd64(p + 8);
    int32_t mx = (int32_t)rd32(p + 16), my = (int32_t)rd32(p + 20), wheel = (int32_t)rd32(p + 24);
    uint32_t sess = rd32(p + 28);

    if (sess != session) {
        release_all();
        session = sess;
        last_tap_seq = 0;
        last_mx = mx;
        last_my = my;
        last_wheel = wheel;
        snprintf(peer_desc, sizeof peer_desc, "%s", from);
        printf("connected: %s\n", from);
        fflush(stdout);
    } else if ((int32_t)(seq - last_seq) <= 0) {
        return;
    }
    last_seq = seq;
    last_rx_ms = now_ms();

    int32_t dx = (int32_t)((uint32_t)mx - (uint32_t)last_mx);
    int32_t dy = (int32_t)((uint32_t)my - (uint32_t)last_my);
    int32_t dw = (int32_t)((uint32_t)wheel - (uint32_t)last_wheel);
    last_mx = mx;
    last_my = my;
    last_wheel = wheel;
    emit_mouse_rel(dx, dy, dw);
    set_keys(buttons);
}

static void apply_tap(const uint8_t *p, const char *from) {
    uint32_t seq = rd32(p + 4);
    int code = (int)rd32(p + 8);
    uint32_t mods = rd32(p + 12);
    uint32_t sess = rd32(p + 28);

    if (sess != session) {
        release_all();
        session = sess;
        last_seq = 0;
        last_tap_seq = 0;
        snprintf(peer_desc, sizeof peer_desc, "%s", from);
        printf("connected: %s\n", from);
        fflush(stdout);
    } else if ((int32_t)(seq - last_tap_seq) <= 0) {
        return;
    }
    last_tap_seq = seq;
    last_rx_ms = now_ms();

    WORD scan = 0, vk = 0;
    DWORD ext = 0;
    if (!evdev_to_win_scan(code, &scan, &vk, &ext)) return;

    int press_shift = (mods & 1) && !(held >> 5 & 1);
    int press_ctrl  = (mods & 2) && !(held >> 6 & 1);
    int press_alt   = (mods & 4) && !(held >> 31 & 1);

    if (press_shift) emit_key(EV_KEY_LEFTSHIFT, 1);
    if (press_ctrl)  emit_key(EV_KEY_LEFTCTRL, 1);
    if (press_alt)   emit_key(EV_KEY_LEFTALT, 1);
    emit_key(code, 1);
    emit_key(code, 0);
    if (press_alt)   emit_key(EV_KEY_LEFTALT, 0);
    if (press_ctrl)  emit_key(EV_KEY_LEFTCTRL, 0);
    if (press_shift) emit_key(EV_KEY_LEFTSHIFT, 0);
}

static int valid(const uint8_t *p) { return p[0] == 'T' && p[1] == 'P' && p[2] == PROTO_VERSION; }

static int handle(const uint8_t *p, const char *from, uint8_t *out) {
    switch (p[3]) {
    case T_STATE:
        apply_state(p, from);
        return 0;
    case T_KEY_TAP:
        apply_tap(p, from);
        return 0;
    case T_PING:
        memcpy(out, p, PKT_SIZE);
        out[3] = T_PONG;
        return PKT_SIZE;
    case T_BYE:
        if (rd32(p + 28) == session) end_session("phone closed the app");
        return 0;
    case T_DISCOVER:
        memset(out, 0, REPLY_SIZE);
        memcpy(out, p, 8);
        out[3] = T_DISCOVER_REPLY;
        gethostname((char *)out + 32, 31);
        return REPLY_SIZE;
    }
    return 0;
}

static void adb_reverse(void) {
    STARTUPINFOA si = {0};
    PROCESS_INFORMATION pi = {0};
    si.cb = sizeof si;
    char cmd[] = "adb reverse tcp:47800 tcp:47800";
    if (CreateProcessA(NULL, cmd, NULL, NULL, FALSE, CREATE_NO_WINDOW, NULL, NULL, &si, &pi)) {
        CloseHandle(pi.hThread);
        CloseHandle(pi.hProcess);
    }
}

static BOOL WINAPI on_ctrl(DWORD type) {
    (void)type;
    running = FALSE;
    return TRUE;
}

int main(int argc, char **argv) {
    int use_adb = 1;
    for (int i = 1; i < argc; i++) {
        if (!strcmp(argv[i], "--no-adb")) use_adb = 0;
        else {
            fprintf(stderr, "usage: %s [--no-adb]\n", argv[0]);
            return 2;
        }
    }

    WSADATA wsa;
    if (WSAStartup(MAKEWORD(2, 2), &wsa) != 0) {
        fprintf(stderr, "WSAStartup failed\n");
        return 1;
    }
    SetConsoleCtrlHandler(on_ctrl, TRUE);

    BOOL one = TRUE;
    SOCKET udp = socket(AF_INET, SOCK_DGRAM, 0);
    struct sockaddr_in any = {0};
    any.sin_family = AF_INET;
    any.sin_port = htons(PORT);
    any.sin_addr.s_addr = htonl(INADDR_ANY);
    setsockopt(udp, SOL_SOCKET, SO_REUSEADDR, (const char *)&one, sizeof one);
    u_long nb = 1;
    ioctlsocket(udp, FIONBIO, &nb);
    if (bind(udp, (struct sockaddr *)&any, sizeof any) == SOCKET_ERROR) {
        fprintf(stderr, "bind udp failed (%d)\n", WSAGetLastError());
        return 1;
    }

    SOCKET tcp = socket(AF_INET, SOCK_STREAM, 0);
    struct sockaddr_in lo = {0};
    lo.sin_family = AF_INET;
    lo.sin_port = htons(PORT);
    lo.sin_addr.s_addr = htonl(INADDR_LOOPBACK);
    setsockopt(tcp, SOL_SOCKET, SO_REUSEADDR, (const char *)&one, sizeof one);
    if (bind(tcp, (struct sockaddr *)&lo, sizeof lo) == SOCKET_ERROR || listen(tcp, 2) == SOCKET_ERROR) {
        fprintf(stderr, "bind tcp failed (%d)\n", WSAGetLastError());
        return 1;
    }

    SOCKET client = INVALID_SOCKET;
    uint8_t cbuf[PKT_SIZE];
    size_t cfill = 0;
    uint64_t next_adb = 0;

    printf("TouchPort Windows receiver ready on port %d (UDP: Wi-Fi, TCP: USB ADB)\n", PORT);
    fflush(stdout);

    while (running) {
        fd_set rfds;
        FD_ZERO(&rfds);
        FD_SET(udp, &rfds);
        FD_SET(tcp, &rfds);
        if (client != INVALID_SOCKET) FD_SET(client, &rfds);
        struct timeval tv = {0, 100000};
        int n = select(0, &rfds, NULL, NULL, &tv);
        uint64_t now = now_ms();

        if (session && held && now - last_rx_ms > RELEASE_TIMEOUT_MS) {
            printf("no packets for %d ms: released all keys\n", RELEASE_TIMEOUT_MS);
            fflush(stdout);
            release_all();
        }
        if (use_adb && client == INVALID_SOCKET && now >= next_adb) {
            adb_reverse();
            next_adb = now + ADB_RETRY_MS;
        }
        if (n <= 0) continue;

        uint8_t buf[256], out[REPLY_SIZE];
        if (FD_ISSET(udp, &rfds)) {
            struct sockaddr_in src;
            int sl = sizeof src;
            int len;
            while ((len = recvfrom(udp, (char *)buf, sizeof buf, 0, (struct sockaddr *)&src, &sl)) > 0) {
                if (len >= PKT_SIZE && valid(buf)) {
                    char from[64];
                    snprintf(from, sizeof from, "UDP %s", inet_ntoa(src.sin_addr));
                    int r = handle(buf, from, out);
                    if (r) sendto(udp, (const char *)out, r, 0, (struct sockaddr *)&src, sl);
                }
                sl = sizeof src;
            }
        }
        if (FD_ISSET(tcp, &rfds)) {
            SOCKET c = accept(tcp, NULL, NULL);
            if (c != INVALID_SOCKET) {
                if (client != INVALID_SOCKET) closesocket(client);
                client = c;
                cfill = 0;
                setsockopt(client, IPPROTO_TCP, TCP_NODELAY, (const char *)&one, sizeof one);
            }
        }
        if (client != INVALID_SOCKET && FD_ISSET(client, &rfds)) {
            int len = recv(client, (char *)cbuf + cfill, (int)(PKT_SIZE - cfill), 0);
            if (len <= 0) {
                closesocket(client);
                client = INVALID_SOCKET;
                end_session("USB cable / ADB closed");
            } else if ((cfill += (size_t)len) == PKT_SIZE) {
                cfill = 0;
                if (valid(cbuf)) {
                    int r = handle(cbuf, "USB (ADB)", out);
                    if (r == PKT_SIZE) send(client, (const char *)out, r, 0);
                }
            }
        }
    }

    release_all();
    if (client != INVALID_SOCKET) closesocket(client);
    closesocket(tcp);
    closesocket(udp);
    WSACleanup();
    printf("\nreceiver stopped\n");
    return 0;
}
