package dev.touchport

/**
 * A key or function the HUD or look-screen tap can trigger.
 * [bit] indexes KEYMAP in receiver/touchport-receiver.c when >= 0, or a special/tap action when < 0.
 * [linuxCode] is the Linux evdev key code used for T_KEY_TAP combos and extra keys.
 */
class Key(val id: String, val label: String, val bit: Int, val linuxCode: Int = 0)

object Keys {
    // Special actions handled on the phone or sent as a one-shot T_KEY_TAP.
    const val WHEEL_UP = -1
    const val WHEEL_DOWN = -2
    const val GYRO_TOGGLE = -3
    const val KEYBOARD_TOGGLE = -4
    const val TAP_KEY = -5
    const val NONE = -6

    // Bits the joystick uses.
    const val W = 0
    const val A = 1
    const val S = 2
    const val D = 3
    const val SHIFT = 5
    const val UP = 51
    const val DOWN = 52
    const val LEFT = 53
    const val RIGHT = 54
    const val LMB = 32
    const val RMB = 33

    val noneKey = Key("NONE", "Disabled (none)", NONE)

    val all = listOf(
        Key("LMB", "Mouse left", LMB),
        Key("RMB", "Mouse right", RMB),
        Key("MMB", "Mouse middle", 34),
        Key("MB4", "Mouse 4 (back)", 35),
        Key("MB5", "Mouse 5 (forward)", 36),
        Key("WHEEL_UP", "Wheel up", WHEEL_UP),
        Key("WHEEL_DOWN", "Wheel down", WHEEL_DOWN),
        Key("KEYBOARD", "Keyboard (type)", KEYBOARD_TOGGLE),
        Key("GYRO", "Gyro on / off", GYRO_TOGGLE),
        Key("SPACE", "Space", 4, 57),
        Key("LSHIFT", "Left Shift", SHIFT, 42),
        Key("LCTRL", "Left Ctrl", 6, 29),
        Key("LALT", "Left Alt", 31, 56),
        Key("TAB", "Tab", 18, 15),
        Key("ESC", "Esc", 19, 1),
        Key("ENTER", "Enter", 30, 28),
        Key("BKSP", "Backspace", 49, 14),
        Key("DEL", "Delete", TAP_KEY, 111),
        Key("HOME", "Home", TAP_KEY, 102),
        Key("END", "End", TAP_KEY, 107),
        Key("1", "1", 20, 2), Key("2", "2", 21, 3), Key("3", "3", 22, 4), Key("4", "4", 23, 5), Key("5", "5", 24, 6),
        Key("6", "6", 43, 7), Key("7", "7", 44, 8), Key("8", "8", 45, 9), Key("9", "9", 46, 10), Key("0", "0", 47, 11),
        Key("W", "W", W, 17), Key("A", "A", A, 30), Key("S", "S", S, 31), Key("D", "D", D, 32),
        Key("B", "B", 16, 48), Key("C", "C", 7, 46), Key("E", "E", 8, 18), Key("F", "F", 9, 33),
        Key("G", "G", 13, 34), Key("H", "H", 14, 35), Key("I", "I", 40, 23), Key("J", "J", 25, 36),
        Key("K", "K", 26, 37), Key("L", "L", 42, 38), Key("M", "M", 28, 50), Key("N", "N", 37, 49),
        Key("O", "O", 41, 24), Key("P", "P", 27, 25), Key("Q", "Q", 10, 16), Key("R", "R", 11, 19),
        Key("T", "T", 15, 20), Key("U", "U", 39, 22), Key("V", "V", 12, 47), Key("X", "X", 29, 45),
        Key("Y", "Y", 38, 21), Key("Z", "Z", 17, 44),
        Key("SLASH", "/ (command)", TAP_KEY, 53),
        Key("MINUS", "- (minus)", TAP_KEY, 12),
        Key("EQUAL", "= (equals)", TAP_KEY, 13),
        Key("LBRACKET", "[", TAP_KEY, 26),
        Key("RBRACKET", "]", TAP_KEY, 27),
        Key("SEMI", ";", TAP_KEY, 39),
        Key("QUOTE", "'", TAP_KEY, 40),
        Key("BSLASH", "\\", TAP_KEY, 43),
        Key("COMMA", ",", TAP_KEY, 51),
        Key("DOT", ".", TAP_KEY, 52),
        Key("GRAVE", "` (console)", 50, 41),
        Key("UP", "Arrow up", UP, 103), Key("DOWN", "Arrow down", DOWN, 108),
        Key("LEFT", "Arrow left", LEFT, 105), Key("RIGHT", "Arrow right", RIGHT, 106),
        Key("CAPS", "Caps Lock", 48, 58),
        Key("F1", "F1", 55, 59), Key("F2", "F2", 56, 60), Key("F3", "F3", 57, 61),
        Key("F4", "F4", 58, 62), Key("F5", "F5", 59, 63), Key("F6", "F6", 60, 64),
        Key("F7", "F7", 61, 65), Key("F8", "F8", 62, 66), Key("F9", "F9", 63, 67),
        Key("F10", "F10", TAP_KEY, 68), Key("F11", "F11 (fullscreen)", TAP_KEY, 87), Key("F12", "F12", TAP_KEY, 88),
    )

    val allWithNone = listOf(noneKey) + all

    private val byId = allWithNone.associateBy { it.id }

    fun byId(id: String): Key = byId[id] ?: byId.getValue("E")
}
