/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */
package escuelaing.edu.co.httpserver;

/**
 *
 * @author jaider.vargas-n
 */
import com.fasterxml.jackson.core.JsonProcessingException;
import escuelaing.edu.co.httpserver.domain.User;
import escuelaing.edu.co.httpserver.services.UserService;
import java.net.*;
import java.io.*;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;
import com.fasterxml.jackson.databind.ObjectMapper;
import escuelaing.edu.co.httpserver.DTOs.CreateUserDTO;
import escuelaing.edu.co.httpserver.exceptions.UserNotFoundException;

public class HttpServer {

    private static final Map<String, String> mimeTypes = new HashMap<String, String>() {
        {
            put("html", "text/html");
            put("css", "text/css");
            put("js", "application/javascript");
            put("png", "image/png");
            put("jpg", "image/jpeg");
            put("jpeg", "image/jpeg");
        }
    };
    public static Map<String, Service> services = new HashMap<String, Service>();
    private static final UserService userService = new UserService();
    private static Path basePath = Paths.get("src/main/resources/static").toAbsolutePath().normalize();

    public static void startServer(String[] args) throws IOException, Exception {
        ServerSocket serverSocket = null;
        try {
            serverSocket = new ServerSocket(35000);
        } catch (IOException e) {
            System.err.println("Could not listen on port: 35000.");
            System.exit(1);
        }
        Socket clientSocket = null;
        Boolean running = true;
        while (running) {
            try {
                System.out.println("Listo para recibir ...");
                clientSocket = serverSocket.accept();
            } catch (IOException e) {
                System.err.println("Accept failed.");
                System.exit(1);
            }

            OutputStream out = new BufferedOutputStream(clientSocket.getOutputStream());
            BufferedReader in = new BufferedReader(
                    new InputStreamReader(
                            clientSocket.getInputStream()));
            String inputLine, outputLine;
            Boolean isFirstLine = true;
            URI requestUri = null;
            String method = null;
            while ((inputLine = in.readLine()) != null) {
                System.out.println("Received: " + inputLine);
                if (isFirstLine) {
                    isFirstLine = false;
                    method = inputLine.split(" ")[0];
                    requestUri = new URI(inputLine.split(" ")[1]);
                    System.out.println("Path: " + requestUri.getPath());
                }
                if (!in.ready()) {
                    break;
                }
            }
            if (requestUri.getPath().startsWith("/api")) {
                out.write(processRequest(requestUri, method).getBytes());
            } // READ FROM DISK
            else {
                readFileService(requestUri, out);
            }
            out.close();
            in.close();
            clientSocket.close();
        }
        serverSocket.close();
    }

    private static String getUser(URI requestUri) {
        String response = null;
        try {
            Long userId = Long.parseLong(requestUri.getQuery().split("=")[1]);
            User user = userService.getUser(userId);
            ObjectMapper mapper = new ObjectMapper();
            String json = mapper.writeValueAsString(user);
            response = getApiResponse("200", json);
        } catch (UserNotFoundException e) {
            String message = "{\"message\":\"" + e.getMessage() + "\"}";
            response = getApiResponse("404", message);
        } catch (Exception e) {
            String message = "{\"message\":\"" + e.getMessage() + "\"}";
            response = getApiResponse("500", message);
        }
        return response;
    }

    private static String deleteUser(URI requestUri) {
        String response = null;
        try {
            Long userId = Long.parseLong(requestUri.getQuery().split("=")[1]);
            userService.deleteUser(userId);
            response = getApiResponse("200");
        } catch (UserNotFoundException e) {
            String message = "{\"message\":\"" + e.getMessage() + "\"}";
            response = getApiResponse("404", message);
        } catch (Exception e) {
            String message = "{\"message\":\"" + e.getMessage() + "\"}";
            response = getApiResponse("500", message);
        }
        return response;
    }

    private static String getApiResponse(String statusCode) {
        String message = getMessageByCode(statusCode);
        String response = "HTTP/1.1 " + statusCode + " " + message + "\r\n"
                + "content-type: application/json\r\n"
                + "\r\n";
        return response;
    }

    private static String getApiResponse(String statusCode, String body) {
        String message = getMessageByCode(statusCode);
        String response = "HTTP/1.1 " + statusCode + " " + message + "\r\n"
                + "content-type: application/json\r\n"
                + "\r\n"
                + body;
        return response;
    }

    private static String getMessageByCode(String statusCode) {
        switch (statusCode) {
            case "200":
                return "OK";
            case "404":
                return "Not Found";
            case "500":
                return "Internal Server Error";
            default:
                return "";
        }

    }

    private static String createUser(URI requestUri) {
        String response = null;
        try {
            String[] parts = requestUri.getQuery().split("=");
            String name = parts[1].split("&")[0];
            int age = Integer.parseInt(parts[2]);
            CreateUserDTO userDTO = new CreateUserDTO(name, age);
            User user = userService.createUser(userDTO);
            ObjectMapper mapper = new ObjectMapper();
            String json = mapper.writeValueAsString(user);
            response = getApiResponse("200", json);
        } catch (Exception e) {
            String message = "{\"message\":\"" + e.getMessage() + "\"}";
            response = getApiResponse("500", message);
        }
        return response;

    }

    private static void readFileService(URI requestUri, OutputStream out) throws IOException {
        String fileName = requestUri.getPath();
        String output = "";

        if (fileName.equals("/")) {
            fileName = "index.html";
        }

        Path filePath = Paths.get(basePath.toString(), fileName);
        if (!Files.exists(filePath) || Files.isDirectory(filePath)) {
            output = "HTTP/1.1 404 Not Found\n\r"
                    + "content-type: text/html\n\r"
                    + "\n\r"
                    + "<h1>File not found 404</h1>";
            byte[] body = "<h1>File not found 404</h1>".getBytes(java.nio.charset.StandardCharsets.UTF_8);

            out.write(output.getBytes(java.nio.charset.StandardCharsets.US_ASCII));
            out.write(body);
            out.flush();
            return;
        } else {
            String mymeType = getMymeType(filePath.getFileName().toString());
            byte[] fileBytes = Files.readAllBytes(filePath);
            output = "HTTP/1.1 200 OK\r\n"
                    + "Content-Type: " + mymeType + "\r\n"
                    + "Content-Length: " + fileBytes.length + "\r\n"
                    + "\r\n";
            out.write(output.getBytes(java.nio.charset.StandardCharsets.US_ASCII));
            out.write(fileBytes);
            out.flush();

        }

    }

    private static String getMymeType(String fileName) {
        String[] parts = fileName.split("\\.");
        String extention = parts[parts.length - 1];
        String mymeType = mimeTypes.get(extention);
        if (mymeType == null || mymeType.isEmpty()) {
            mymeType = "application/octet-stream";
        }
        return mymeType;
    }

    public static void get(String route, Service s) {
        services.put(route, s);
    }

    public static void staticfiles(String route) {

    }

    private static String processRequest(URI requestUri, String method) {
        //String outputLine = "";
        String serviceRoute = requestUri.getPath().substring(4);
        Service service = services.get(serviceRoute);
        HttpRequest request = new HttpRequest(requestUri);
        HttpResponse response = new HttpResponse();
              //  switch (method) {
            //case "GET":
                //outputLine = getUser(requestUri);
              //  break;
            //case "POST":
                //outputLine = createUser(requestUri);
              //  break;
            //case "DELETE":
                //outputLine = deleteUser(requestUri);
              //  break;
            //default:
                //outputLine = "HTTP/1.1 404 Not Found\n\r"
              //          + "content-type: text/html\n\r"
            //            + "\n\r"
          //              + "<h1>Resource not found 404</h1>";

        //}
        //byte[] apiResponse = outputLine.getBytes();
        return getApiResponse("200",service.executeService(request, response));

    
    }
}
