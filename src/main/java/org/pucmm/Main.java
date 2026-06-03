package org.pucmm;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        System.out.print("Ingrese una URL valida (ej. http://example.com): ");
        String urlString = scanner.nextLine();

        HttpClient client = HttpClient.newHttpClient();

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(urlString))
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            String contentType = response.headers().firstValue("Content-Type").orElse("Desconocido");
            System.out.println("\n=== Resultados de la Peticion ===");
            System.out.println("a) Tipo de recurso retornado: " + contentType);

            if (contentType.toLowerCase().contains("text/html")) {
                String htmlBody = response.body();

                String[] lines = htmlBody.split("\\r\\n|\\r|\\n");
                System.out.println("b.1) Cantidad de lineas del recurso: " + lines.length);

                Document doc = Jsoup.parse(htmlBody, urlString);

                Elements paragraphs = doc.select("p");
                System.out.println("b.2) Cantidad de parrafos (<p>): " + paragraphs.size());

                Elements imagesInParagraphs = doc.select("p img");
                System.out.println("b.3) Cantidad de imagenes (<img>) dentro de parrafos: " + imagesInParagraphs.size());

                Elements forms = doc.select("form");
                long getCount = forms.stream().filter(f -> f.attr("method").equalsIgnoreCase("get") || f.attr("method").isEmpty()).count();
                long postCount = forms.stream().filter(f -> f.attr("method").equalsIgnoreCase("post")).count();
                System.out.println("b.4) Formularios encontrados: " + forms.size() + " (GET: " + getCount + ", POST: " + postCount + ")");

                int formCounter = 1;
                for (Element form : forms) {
                    String method = form.attr("method").toUpperCase();
                    if (method.isEmpty()) method = "GET";

                    System.out.println("\n--- Formulario " + formCounter + " [" + method + "] ---");

                    Elements inputs = form.select("input");
                    for (Element input : inputs) {
                        String inputType = input.attr("type");
                        if (inputType.isEmpty()) inputType = "text";
                        System.out.println("  - Input tipo: [" + inputType + "]");
                    }

                    if (method.equals("POST")) {
                        String actionUrl = form.absUrl("action");
                        if (actionUrl.isEmpty()) {
                            actionUrl = urlString;
                        }

                        System.out.println("\n  >> Detectado formulario POST. Ejecutando peticion a: " + actionUrl);

                        String formData = "asignatura=practica1";

                        HttpRequest postRequest = HttpRequest.newBuilder()
                                .uri(URI.create(actionUrl))
                                .header("Content-Type", "application/x-www-form-urlencoded")
                                .header("matricula-id", "150326")
                                .POST(HttpRequest.BodyPublishers.ofString(formData))
                                .build();

                        try {
                            HttpResponse<String> postResponse = client.send(postRequest, HttpResponse.BodyHandlers.ofString());
                            System.out.println("  >> Respuesta POST status code: " + postResponse.statusCode());
                        } catch (Exception e) {
                            System.out.println("  >> Error al ejecutar peticion POST: " + e.getMessage());
                        }
                    }
                    formCounter++;
                }
            } else {
                System.out.println("El recurso no es un documento HTML. No se realizara el analisis de etiquetas.");
            }

        } catch (IllegalArgumentException e) {
            System.err.println("URL invalida. Asegurese de incluir el protocolo (ej. http:// o https://).");
        } catch (Exception e) {
            System.err.println("Ocurrio un error al procesar la peticion: " + e.getMessage());
        }
    }
}