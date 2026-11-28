package net.morphismmc.jgdt.renderdoc;

/**
 * Input keys defined by {@code RENDERDOC_InputButton} in {@code renderdoc_app.h}.
 */
public enum InputButton {
    KEY_0(0x30),
    KEY_1(0x31),
    KEY_2(0x32),
    KEY_3(0x33),
    KEY_4(0x34),
    KEY_5(0x35),
    KEY_6(0x36),
    KEY_7(0x37),
    KEY_8(0x38),
    KEY_9(0x39),

    A(0x41),
    B(0x42),
    C(0x43),
    D(0x44),
    E(0x45),
    F(0x46),
    G(0x47),
    H(0x48),
    I(0x49),
    J(0x4A),
    K(0x4B),
    L(0x4C),
    M(0x4D),
    N(0x4E),
    O(0x4F),
    P(0x50),
    Q(0x51),
    R(0x52),
    S(0x53),
    T(0x54),
    U(0x55),
    V(0x56),
    W(0x57),
    X(0x58),
    Y(0x59),
    Z(0x5A),

    NON_PRINTABLE(0x100),
    DIVIDE(0x101),
    MULTIPLY(0x102),
    SUBTRACT(0x103),
    PLUS(0x104),

    F1(0x105),
    F2(0x106),
    F3(0x107),
    F4(0x108),
    F5(0x109),
    F6(0x10A),
    F7(0x10B),
    F8(0x10C),
    F9(0x10D),
    F10(0x10E),
    F11(0x10F),
    F12(0x110),

    HOME(0x111),
    END(0x112),
    INSERT(0x113),
    DELETE(0x114),
    PAGE_UP(0x115),
    PAGE_DOWN(0x116),

    BACKSPACE(0x117),
    TAB(0x118),
    PRINT_SCREEN(0x119),
    PAUSE(0x11A);

    private final int nativeValue;

    InputButton(int nativeValue) {
        this.nativeValue = nativeValue;
    }

    public int nativeValue() {
        return nativeValue;
    }
}
