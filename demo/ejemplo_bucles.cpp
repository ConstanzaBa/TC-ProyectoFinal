// Ejemplo con for (con declaracion en la inicializacion), while, break y continue

int f(int n) {
    int s = 0;
    for (int i = 0; i < n; i++) {
        if (i == 3) { continue; }
        if (i > 8) { break; }
        s = s + i;
    }
    while (s > 100) {
        s = s - 1;
        if (s == 50) { break; }
    }
    return s;
}
int main() {
    int x = f(10);
    for (int j = 0; j < 3; j++) { x = x + j; }
    return x;
}
