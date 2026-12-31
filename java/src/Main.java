import java.io.IOException;
import java.nio.file.Path;

public final class Main {

    public static void main(String[] args) throws Exception {
        int wanted = args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        Path web = Path.of(args.length > 1 ? args[1] : "web/dist");
        for (int port = wanted; port < wanted + 20; port++) {
            try {
                ApiServer server = new ApiServer(port, web);
                server.start();
                if (port != wanted) {
                    System.out.println("port " + wanted + " was busy, using " + port + " instead");
                }
                System.out.println("sudoku on http://localhost:" + port + "  (page: " + web.toAbsolutePath() + ")");
                return;
            } catch (IOException e) {
                if (port == wanted + 19) {
                    throw e;
                }
            }
        }
    }
}
