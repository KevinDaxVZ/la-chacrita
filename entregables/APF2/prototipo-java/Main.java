import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import java.io.*;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Mi Chacrita - Backend real en Java puro (sin dependencias externas).
 * Expone una API REST simple y sirve los archivos estaticos del prototipo
 * (MiChacrita_Demo.html, img/) para poder abrir todo desde una URL:
 *   http://localhost:8080/
 *
 * Compilar:  javac Main.java
 * Ejecutar:  java Main
 */
public class Main {

    // ---------- Modelos ----------
    static class Producto {
        int id; String nombre, emoji; double precio; int stock;
        Producto(int id, String nombre, String emoji, double precio, int stock){
            this.id=id; this.nombre=nombre; this.emoji=emoji; this.precio=precio; this.stock=stock;
        }
        String toJson(){
            return "{\"id\":"+id+",\"nombre\":"+js(nombre)+",\"emoji\":"+js(emoji)+",\"precio\":"+precio+",\"stock\":"+stock+"}";
        }
    }
    static class Agricultor {
        int id; String nombre, iniciales, chacra, distancia; double rating;
        List<Producto> productos;
        Agricultor(int id,String nombre,String iniciales,String chacra,String distancia,double rating,List<Producto> productos){
            this.id=id;this.nombre=nombre;this.iniciales=iniciales;this.chacra=chacra;this.distancia=distancia;this.rating=rating;this.productos=productos;
        }
        String toJson(){
            StringBuilder sb = new StringBuilder();
            sb.append("{\"id\":").append(id)
              .append(",\"nombre\":").append(js(nombre))
              .append(",\"iniciales\":").append(js(iniciales))
              .append(",\"chacra\":").append(js(chacra))
              .append(",\"distancia\":").append(js(distancia))
              .append(",\"rating\":").append(rating)
              .append(",\"productos\":[");
            for(int i=0;i<productos.size();i++){ if(i>0) sb.append(","); sb.append(productos.get(i).toJson()); }
            sb.append("]}");
            return sb.toString();
        }
    }
    static class ItemPedido {
        int productoId; String nombre, emoji; double precio; int cantidad;
        ItemPedido(int productoId,String nombre,String emoji,double precio,int cantidad){
            this.productoId=productoId;this.nombre=nombre;this.emoji=emoji;this.precio=precio;this.cantidad=cantidad;
        }
        String toJson(){
            return "{\"productoId\":"+productoId+",\"nombre\":"+js(nombre)+",\"emoji\":"+js(emoji)+",\"precio\":"+precio+",\"cantidad\":"+cantidad+"}";
        }
    }
    static class Pedido {
        int id; int agricultorId; String agricultorNombre; String compradorEmail;
        List<ItemPedido> items; double total; String estado; Integer rating; String comentario;
        Pedido(int id,int agricultorId,String agricultorNombre,String compradorEmail,List<ItemPedido> items,double total){
            this.id=id;this.agricultorId=agricultorId;this.agricultorNombre=agricultorNombre;this.compradorEmail=compradorEmail;
            this.items=items;this.total=total;this.estado="confirmado";this.rating=null;this.comentario=null;
        }
        String toJson(){
            StringBuilder sb = new StringBuilder();
            sb.append("{\"id\":").append(id)
              .append(",\"agricultorId\":").append(agricultorId)
              .append(",\"agricultorNombre\":").append(js(agricultorNombre))
              .append(",\"compradorEmail\":").append(js(compradorEmail))
              .append(",\"total\":").append(total)
              .append(",\"estado\":").append(js(estado))
              .append(",\"rating\":").append(rating == null ? "null" : rating)
              .append(",\"comentario\":").append(js(comentario))
              .append(",\"items\":[");
            for(int i=0;i<items.size();i++){ if(i>0) sb.append(","); sb.append(items.get(i).toJson()); }
            sb.append("]}");
            return sb.toString();
        }
    }

    // ---------- Datos en memoria (semilla identica a la demo) ----------
    static List<Agricultor> AGRICULTORES = new ArrayList<>();
    static List<Pedido> PEDIDOS = Collections.synchronizedList(new ArrayList<>());
    static AtomicInteger NEXT_PEDIDO_ID = new AtomicInteger(100);
    static AtomicInteger NEXT_PRODUCTO_ID = new AtomicInteger(900);
    static Map<String,String[]> CUENTAS = new HashMap<>(); // email -> [password, role]

    static void seed(){
        AGRICULTORES.add(new Agricultor(1,"Don José R.","JR","Chacra El Naranjal","2.1 km",4.8, new ArrayList<>(Arrays.asList(
            new Producto(11,"Naranja","🍊",3.0,80),
            new Producto(12,"Pacay","🥭",5.5,20),
            new Producto(13,"Limón","🍋",4.0,45)
        ))));
        AGRICULTORES.add(new Agricultor(2,"Doña María T.","MT","Chacra Las Palmeras","4.5 km",4.6, new ArrayList<>(Arrays.asList(
            new Producto(21,"Palta","🥑",6.0,30),
            new Producto(22,"Limón","🍋",3.5,25)
        ))));
        AGRICULTORES.add(new Agricultor(3,"Luis C.","LC","Chacra San Pedro","12 km",4.9, new ArrayList<>(Arrays.asList(
            new Producto(31,"Papa","🥔",2.5,100),
            new Producto(32,"Choclo","🌽",3.0,60)
        ))));
        AGRICULTORES.add(new Agricultor(4,"Rosa Huamán","RH","Chacra Santa Rosa","6.8 km",4.7, new ArrayList<>(Arrays.asList(
            new Producto(41,"Naranja","🍊",2.8,120),
            new Producto(42,"Mandarina","🍊",3.5,55),
            new Producto(43,"Piña","🍍",4.5,30)
        ))));
        AGRICULTORES.add(new Agricultor(5,"Pedro Ñahui","PÑ","Chacra Los Andes","9.3 km",4.5, new ArrayList<>(Arrays.asList(
            new Producto(51,"Naranja","🍊",3.2,40),
            new Producto(52,"Zanahoria","🥕",2.2,70),
            new Producto(53,"Cebolla","🧅",2.0,90)
        ))));
        AGRICULTORES.add(new Agricultor(6,"Doña Carmen V.","CV","Chacra La Esperanza","15 km",4.9, new ArrayList<>(Arrays.asList(
            new Producto(61,"Fresa","🍓",7.0,25),
            new Producto(62,"Durazno","🍑",5.0,35),
            new Producto(63,"Uva","🍇",6.5,40)
        ))));
        CUENTAS.put("comprador@michacrita.pe", new String[]{"1234","comprador"});
        CUENTAS.put("agricultor@michacrita.pe", new String[]{"1234","agricultor"});

        // ---- Pedidos de ejemplo ya calificados (reseñas) para que la demo no empiece vacia ----
        seedPedidoCalificado(1, "cliente.demo1@gmail.com", new int[]{11,2, 13,1}, 5, "Excelente calidad, las naranjas llegaron bien frescas y el precio justo.");
        seedPedidoCalificado(1, "cliente.demo2@gmail.com", new int[]{12,1}, 4, "Buen producto, aunque demoró un poco en confirmar el pedido.");
        seedPedidoCalificado(2, "cliente.demo3@gmail.com", new int[]{21,3}, 5, "Las paltas estaban en su punto, muy amable la señora María.");
        seedPedidoCalificado(4, "cliente.demo4@gmail.com", new int[]{41,5}, 4, "Buena atención, la piña estuvo riquísima.");
        seedPedidoCalificado(5, "cliente.demo5@gmail.com", new int[]{51,2, 52,1}, 5, "Todo fresco y bien pesado, recomendado.");
        seedPedidoCalificado(6, "cliente.demo6@gmail.com", new int[]{61,2}, 5, "Las fresas más dulces que he probado, volveré a comprar.");
    }

    static void seedPedidoCalificado(int agricultorId, String compradorEmail, int[] itemsPares, int puntaje, String comentario){
        Agricultor a = findAgricultor(agricultorId);
        List<ItemPedido> items = new ArrayList<>();
        double total = 0;
        for(int i = 0; i < itemsPares.length; i += 2){
            int prodId = itemsPares[i];
            int cant = itemsPares[i+1];
            for(Producto p : a.productos){
                if(p.id == prodId){
                    items.add(new ItemPedido(p.id, p.nombre, p.emoji, p.precio, cant));
                    total += p.precio * cant;
                }
            }
        }
        Pedido pedido = new Pedido(NEXT_PEDIDO_ID.getAndIncrement(), agricultorId, a.nombre, compradorEmail, items, total);
        pedido.estado = "entregado";
        pedido.rating = puntaje;
        pedido.comentario = comentario;
        PEDIDOS.add(pedido);
    }

    static Agricultor findAgricultor(int id){
        for(Agricultor a: AGRICULTORES) if(a.id==id) return a;
        return null;
    }
    static Pedido findPedido(int id){
        for(Pedido p: PEDIDOS) if(p.id==id) return p;
        return null;
    }
    static String js(String s){
        if(s==null) return "null";
        return "\"" + s.replace("\\","\\\\").replace("\"","\\\"") + "\"";
    }

    static Map<String,String> parseForm(String body){
        Map<String,String> map = new HashMap<>();
        if(body == null || body.isEmpty()) return map;
        for(String pair : body.split("&")){
            String[] kv = pair.split("=",2);
            try {
                String k = URLDecoder.decode(kv[0], "UTF-8");
                String v = kv.length>1 ? URLDecoder.decode(kv[1], "UTF-8") : "";
                map.put(k,v);
            } catch (Exception ignored){}
        }
        return map;
    }
    static String readBody(HttpExchange ex) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        InputStream is = ex.getRequestBody();
        byte[] buf = new byte[4096]; int n;
        while((n = is.read(buf)) != -1) bos.write(buf,0,n);
        return bos.toString("UTF-8");
    }
    static void sendJson(HttpExchange ex, int code, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
        ex.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
        ex.sendResponseHeaders(code, bytes.length);
        try(OutputStream os = ex.getResponseBody()){ os.write(bytes); }
    }

    public static void main(String[] args) throws IOException {
        seed();
        int[] candidatos = {8080, 8090, 5050, 3000, 9090};
        int port = -1;
        HttpServer server = null;
        for(int p : candidatos){
            try {
                server = HttpServer.create(new InetSocketAddress(p), 0);
                port = p;
                break;
            } catch (java.net.BindException e){
                System.out.println("Puerto " + p + " ocupado, probando el siguiente...");
            }
        }
        if(server == null){
            System.out.println("No se pudo encontrar un puerto libre entre: " + Arrays.toString(candidatos));
            System.out.println("Cierra otros programas que usen esos puertos (o edita 'candidatos' en Main.java) e intenta de nuevo.");
            return;
        }

        // ----- API: agricultores -----
        server.createContext("/api/agricultores", ex -> {
            if(!"GET".equals(ex.getRequestMethod())){ sendJson(ex,405,"{\"error\":\"method\"}"); return; }
            StringBuilder sb = new StringBuilder("[");
            for(int i=0;i<AGRICULTORES.size();i++){ if(i>0) sb.append(","); sb.append(AGRICULTORES.get(i).toJson()); }
            sb.append("]");
            sendJson(ex, 200, sb.toString());
        });

        // ----- API: login -----
        server.createContext("/api/login", ex -> {
            if(!"POST".equals(ex.getRequestMethod())){ sendJson(ex,405,"{\"error\":\"method\"}"); return; }
            Map<String,String> form = parseForm(readBody(ex));
            String email = form.getOrDefault("email","").trim().toLowerCase();
            String pass = form.getOrDefault("password","");
            String[] cuenta = CUENTAS.get(email);
            if(cuenta != null && cuenta[0].equals(pass)){
                sendJson(ex, 200, "{\"ok\":true,\"role\":"+js(cuenta[1])+"}");
            } else {
                sendJson(ex, 200, "{\"ok\":false}");
            }
        });

        // ----- API: pedidos (GET lista / POST crear) -----
        server.createContext("/api/pedidos", ex -> {
            try {
                String method = ex.getRequestMethod();
                String path = ex.getRequestURI().getPath(); // /api/pedidos  or /api/pedidos/{id}/avanzar etc.
                String[] parts = path.split("/"); // ["", "api", "pedidos", "{id}", "accion"]
                if(method.equals("GET") && parts.length == 3){
                    StringBuilder sb = new StringBuilder("[");
                    synchronized (PEDIDOS){
                        for(int i=0;i<PEDIDOS.size();i++){ if(i>0) sb.append(","); sb.append(PEDIDOS.get(i).toJson()); }
                    }
                    sb.append("]");
                    sendJson(ex, 200, sb.toString());
                } else if(method.equals("POST") && parts.length == 3){
                    Map<String,String> form = parseForm(readBody(ex));
                    int agricultorId = Integer.parseInt(form.getOrDefault("agricultorId","0"));
                    String compradorEmail = form.getOrDefault("compradorEmail","");
                    String itemsSpec = form.getOrDefault("items",""); // "11:2,12:1"
                    Agricultor a = findAgricultor(agricultorId);
                    if(a == null){ sendJson(ex,404,"{\"error\":\"agricultor no existe\"}"); return; }
                    List<ItemPedido> items = new ArrayList<>();
                    double total = 0;
                    for(String part : itemsSpec.split(",")){
                        if(part.isEmpty()) continue;
                        String[] pc = part.split(":");
                        int prodId = Integer.parseInt(pc[0]);
                        int cant = Integer.parseInt(pc[1]);
                        for(Producto p : a.productos){
                            if(p.id == prodId){
                                items.add(new ItemPedido(p.id, p.nombre, p.emoji, p.precio, cant));
                                total += p.precio * cant;
                            }
                        }
                    }
                    Pedido pedido = new Pedido(NEXT_PEDIDO_ID.getAndIncrement(), agricultorId, a.nombre, compradorEmail, items, total);
                    PEDIDOS.add(pedido);
                    sendJson(ex, 200, pedido.toJson());
                } else if(method.equals("POST") && parts.length == 5 && parts[4].equals("avanzar")){
                    int id = Integer.parseInt(parts[3]);
                    Pedido p = findPedido(id);
                    if(p == null){ sendJson(ex,404,"{\"error\":\"no existe\"}"); return; }
                    if(p.estado.equals("confirmado")) p.estado = "listo";
                    else if(p.estado.equals("listo")) p.estado = "entregado";
                    sendJson(ex, 200, p.toJson());
                } else if(method.equals("POST") && parts.length == 5 && parts[4].equals("calificar")){
                    int id = Integer.parseInt(parts[3]);
                    Pedido p = findPedido(id);
                    if(p == null){ sendJson(ex,404,"{\"error\":\"no existe\"}"); return; }
                    Map<String,String> form = parseForm(readBody(ex));
                    p.rating = Integer.parseInt(form.getOrDefault("puntaje","5"));
                    String com = form.get("comentario");
                    if(com != null && !com.trim().isEmpty()) p.comentario = com.trim();
                    sendJson(ex, 200, p.toJson());
                } else {
                    sendJson(ex, 404, "{\"error\":\"ruta no encontrada\"}");
                }
            } catch (Exception e){
                try { sendJson(ex, 500, "{\"error\":"+js(String.valueOf(e))+"}"); } catch (IOException ignored){}
            }
        });

        // ----- API: productos (POST publicar nuevo, del agricultor logueado id=1) -----
        server.createContext("/api/productos", ex -> {
            if(!"POST".equals(ex.getRequestMethod())){ sendJson(ex,405,"{\"error\":\"method\"}"); return; }
            Map<String,String> form = parseForm(readBody(ex));
            String nombre = form.getOrDefault("nombre","Producto");
            double precio = Double.parseDouble(form.getOrDefault("precio","0"));
            Agricultor a = findAgricultor(1);
            Producto p = new Producto(NEXT_PRODUCTO_ID.getAndIncrement(), nombre, "🌱", precio, 50);
            a.productos.add(p);
            sendJson(ex, 200, p.toJson());
        });

        // ----- Archivos estaticos (sirve la carpeta "proyecto/" completa) -----
        Path webRoot = Paths.get(System.getProperty("user.dir")).getParent(); // backend/ -> proyecto/
        server.createContext("/", ex -> {
            String path = ex.getRequestURI().getPath();
            if(path.equals("/")) path = "/MiChacrita_Demo.html";
            Path file = webRoot.resolve(path.substring(1)).normalize();
            if(!file.startsWith(webRoot) || !Files.exists(file) || Files.isDirectory(file)){
                byte[] msg = "404 - archivo no encontrado".getBytes(StandardCharsets.UTF_8);
                ex.sendResponseHeaders(404, msg.length);
                try(OutputStream os = ex.getResponseBody()){ os.write(msg); }
                return;
            }
            String ct = "application/octet-stream";
            String fn = file.getFileName().toString().toLowerCase();
            if(fn.endsWith(".html")) ct = "text/html; charset=utf-8";
            else if(fn.endsWith(".js")) ct = "application/javascript";
            else if(fn.endsWith(".css")) ct = "text/css";
            else if(fn.endsWith(".jpg") || fn.endsWith(".jpeg")) ct = "image/jpeg";
            else if(fn.endsWith(".png")) ct = "image/png";
            byte[] bytes = Files.readAllBytes(file);
            ex.getResponseHeaders().add("Content-Type", ct);
            ex.sendResponseHeaders(200, bytes.length);
            try(OutputStream os = ex.getResponseBody()){ os.write(bytes); }
        });

        server.setExecutor(null);
        server.start();
        System.out.println("=================================================");
        System.out.println("  Mi Chacrita backend corriendo en:");
        System.out.println("  http://localhost:" + port + "/");
        System.out.println("  (Ctrl+C para detener)");
        System.out.println("=================================================");
    }
}
