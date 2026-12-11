package task3_lsp_isp;

public class Ostrich extends Bird {
    @Override
    public void fly() {
        throw new UnsupportedOperationException("An ostrich cannot fly");
    }
}
