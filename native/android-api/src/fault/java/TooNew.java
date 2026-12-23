/** Android 8 has no Math.fma. If the check ever lets this pass, the check is broken. */
class TooNew {
    static double tooNew(double a) {
        return Math.fma(a, a, a);
    }
}
