package doppel.led;

/** Códigos NEC de los mandos de tiras LED (tabla pública de WLED, ir_codes.h). */
class Codigos {
    static final String[] MANDOS = {"24 teclas A", "24 teclas B", "44 teclas"};

    // Cada tecla: "texto|color|código", en el orden del mando físico (4 columnas).
    private static final String[] T24 = {
        "Brillo +|333340", "Brillo −|333340", "Apagar|333340", "Encender|333340",
        "Rojo|FF0000", "Verde|00C000", "Azul|0030FF", "Blanco|FFFFFF",
        "Rojo claro|FF4020", "Verde claro|40E060", "Azul claro|3060FF", "Flash|333340",
        "Naranja|FF7000", "Turquesa|00D0B0", "Morado|7030D0", "Strobe|333340",
        "Ámbar|FFA000", "Cian|00C8E8", "Magenta|C030C0", "Fade|333340",
        "Amarillo|FFE000", "Aqua|0098C8", "Rosa|FF60B0", "Smooth|333340"};
    private static final int[] A = {
        0xF700FF, 0xF7807F, 0xF740BF, 0xF7C03F, 0xF720DF, 0xF7A05F, 0xF7609F, 0xF7E01F,
        0xF710EF, 0xF7906F, 0xF750AF, 0xF7D02F, 0xF730CF, 0xF7B04F, 0xF7708F, 0xF7F00F,
        0xF708F7, 0xF78877, 0xF748B7, 0xF7C837, 0xF728D7, 0xF7A857, 0xF76897, 0xF7E817};
    private static final int[] B = {
        0xFF906F, 0xFFB847, 0xFFF807, 0xFFB04F, 0xFF9867, 0xFFD827, 0xFF8877, 0xFFA857,
        0xFFE817, 0xFF48B7, 0xFF6897, 0xFFB24D, 0xFF02FD, 0xFF32CD, 0xFF20DF, 0xFF00FF,
        0xFF50AF, 0xFF7887, 0xFF708F, 0xFF58A7, 0xFF38C7, 0xFF28D7, 0xFFF00F, 0xFF30CF};
    private static final String[] T44 = {
        "Brillo +|333340", "Brillo −|333340", "Pausa|333340", "Encender / Apagar|333340",
        "Rojo|FF0000", "Verde|00C000", "Azul|0030FF", "Blanco|FFFFFF",
        "Rojo claro|FF4020", "Verde claro|40E060", "Azul claro|3060FF", "Blanco cálido 2|FFD090",
        "Naranja|FF7000", "Turquesa|00D0B0", "Morado|7030D0", "Blanco cálido|FFE4C0",
        "Ámbar|FFA000", "Cian|00C8E8", "Magenta|C030C0", "Blanco frío|D8ECFF",
        "Amarillo|FFE000", "Aqua|0098C8", "Rosa|FF60B0", "Blanco frío 2|B8DCFF",
        "Rojo +|601818", "Verde +|185018", "Azul +|182868", "Rápido|333340",
        "Rojo −|601818", "Verde −|185018", "Azul −|182868", "Lento|333340",
        "DIY 1|333340", "DIY 2|333340", "DIY 3|333340", "Auto|333340",
        "DIY 4|333340", "DIY 5|333340", "DIY 6|333340", "Flash|333340",
        "Salto 3|333340", "Salto 7|333340", "Fade 3|333340", "Fade 7|333340"};
    private static final int[] C = {
        0xFF3AC5, 0xFFBA45, 0xFF827D, 0xFF02FD, 0xFF1AE5, 0xFF9A65, 0xFFA25D, 0xFF22DD,
        0xFF2AD5, 0xFFAA55, 0xFF926D, 0xFF12ED, 0xFF0AF5, 0xFF8A75, 0xFFB24D, 0xFF32CD,
        0xFF38C7, 0xFFB847, 0xFF7887, 0xFFF807, 0xFF18E7, 0xFF9867, 0xFF58A7, 0xFFD827,
        0xFF28D7, 0xFFA857, 0xFF6897, 0xFFE817, 0xFF08F7, 0xFF8877, 0xFF48B7, 0xFFC837,
        0xFF30CF, 0xFFB04F, 0xFF708F, 0xFFF00F, 0xFF10EF, 0xFF906F, 0xFF50AF, 0xFFD02F,
        0xFF20DF, 0xFFA05F, 0xFF609F, 0xFFE01F};

    static final String[][] TECLAS = {T24, T24, T44};
    static final int[][] CODIGOS = {A, B, C};

    /** Trama NEC en microsegundos (encendido, apagado, …), primero el bit alto. */
    static int[] nec(int codigo) {
        int[] p = new int[68];
        p[0] = 9000;
        p[1] = 4500;
        for (int i = 0; i < 32; i++) {
            p[2 + i * 2] = 560;
            p[3 + i * 2] = (codigo >>> (31 - i) & 1) == 1 ? 1690 : 560;
        }
        p[66] = 560;
        p[67] = 40000;
        return p;
    }

    /** Sector (0 a n-1) de una rueda cuyo sector 0 está centrado arriba y avanza a la derecha. */
    static int sector(double dx, double dy, int n) {
        double vuelta = Math.toDegrees(Math.atan2(dx, -dy)) / 360;
        return Math.floorMod(Math.round(vuelta * n), n);
    }

    /** Comprobación en el PC: la ejecuta compilar.sh. */
    public static void main(String[] a) {
        for (int m = 0; m < CODIGOS.length; m++) {
            if (TECLAS[m].length != CODIGOS[m].length) throw new AssertionError(MANDOS[m]);
            java.util.Set<Integer> vistos = new java.util.HashSet<>();
            for (int c : CODIGOS[m]) {
                if (((c >> 8 & 255) ^ (c & 255)) != 255 || !vistos.add(c))
                    throw new AssertionError(MANDOS[m] + " " + Integer.toHexString(c));
            }
        }
        int[] p = nec(0xF7C03F);
        if (p[17] != 560 || p[19] != 1690 || p[27] != 560 || p[65] != 1690) throw new AssertionError("trama");
        if (sector(0, -1, 15) != 0 || sector(-0.01, -1, 15) != 0 || sector(1, 0, 4) != 1
            || sector(0, 1, 4) != 2 || sector(-1, 0, 4) != 3 || sector(5, 5, 1) != 0) throw new AssertionError("sector");
        System.out.println("codigos OK");
    }
}
