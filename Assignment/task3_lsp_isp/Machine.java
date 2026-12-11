package task3_lsp_isp;

// Starter: some machines cannot perform every operation in this interface.
public interface Machine {
    void print(String document);
    void scan(String document);
    void fax(String document);
}
