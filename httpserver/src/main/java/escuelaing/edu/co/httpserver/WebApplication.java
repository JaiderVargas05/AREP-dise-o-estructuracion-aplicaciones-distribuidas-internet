
package escuelaing.edu.co.httpserver;

import static escuelaing.edu.co.httpserver.HttpServer.get;
import static escuelaing.edu.co.httpserver.HttpServer.startServer;
import static escuelaing.edu.co.httpserver.HttpServer.staticfiles;

/**
 *
 * @author jaider.vargas-n
 */

public class WebApplication {
    public static void main(String[] args) throws Exception {
        staticfiles("/webroot");
        get("/hello", (req, resp) -> "Hello " + req.getValue("name"));
        get("/pi", (req, resp) -> {
            return String.valueOf(Math.PI); 
        });
        startServer(args);

    }
    
    
}
