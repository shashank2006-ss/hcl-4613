package task3_lsp_isp;

public class BasicPrinter implements Machine {
    @Override
    public void print(String document) {
        System.out.println("Printing: " + document);
    }

    @Override
    public void scan(String document) {
        throw new UnsupportedOperationException("Scanning is not supported");
    }

    @Override
    public void fax(String document) {
        throw new UnsupportedOperationException("Faxing is not supported");
    }
}
