import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * ============================================================
 *  SERVIDOR DE CHAT BIDIRECCIONAL - SOCKETS TCP EN JAVA
 *  Puerto: 5000  |  IP: 127.0.0.1 (localhost)
 * ============================================================
 */
public class Servidor {

    // ── Configuración de red ──────────────────────────────────
    private static final int    PUERTO    = 5000;
    private static final String IP_LOCAL  = "127.0.0.1";

    // ── Estado de la sesión ───────────────────────────────────
    private ServerSocket serverSocket;
    private Socket       clienteSocket;
    private BufferedReader  entradaCliente;
    private PrintWriter     salidaCliente;
    private BufferedReader  entradaConsola;
    private String          nombreCliente = "Cliente";

    // ─────────────────────────────────────────────────────────
    public static void main(String[] args) {
        new Servidor().iniciar();
    }

    // ── Arranque del servidor ─────────────────────────────────
    public void iniciar() {
        System.out.println("╔══════════════════════════════════════════╗");
        System.out.println("║      SERVIDOR DE CHAT - SOCKETS TCP      ║");
        System.out.println("╚══════════════════════════════════════════╝");
        System.out.println(" IP   del servidor : " + IP_LOCAL);
        System.out.println(" Puerto            : " + PUERTO);
        System.out.println("──────────────────────────────────────────");
        System.out.println(" [INFO] Esperando conexión del cliente...\n");

        try {
            // 1. Crear socket servidor y quedar a la escucha
            serverSocket = new ServerSocket(PUERTO,
                                            50,
                                            InetAddress.getByName(IP_LOCAL));

            // 2. Bloquear hasta que un cliente se conecte
            clienteSocket   = serverSocket.accept();

            // 3. Abrir flujos de E/S con el cliente
            entradaCliente  = new BufferedReader(
                                  new InputStreamReader(clienteSocket.getInputStream()));
            salidaCliente   = new PrintWriter(clienteSocket.getOutputStream(), true);
            entradaConsola  = new BufferedReader(new InputStreamReader(System.in));

            // 4. Recibir credenciales del cliente
            recibirCredenciales();

            System.out.println("\n [INFO] Chat iniciado. Escribe tu mensaje y presiona ENTER.");
            System.out.println(" [INFO] Escribe 'salir' para terminar la sesión.\n");
            System.out.println("──────────────────────────────────────────");

            // 5. Lanzar hilo que escucha los mensajes del cliente
            Thread hiloEscucha = new Thread(this::escucharCliente);
            hiloEscucha.setDaemon(true);
            hiloEscucha.start();

            // 6. Bucle principal: el servidor escribe mensajes
            enviarMensajes();

        } catch (IOException e) {
            System.err.println("[ERROR] Fallo en el servidor: " + e.getMessage());
        } finally {
            cerrarConexion();
        }
    }

    // ── Recibe y valida las credenciales del cliente ──────────
    private void recibirCredenciales() throws IOException {
        System.out.println("──────────────────────────────────────────");
        System.out.println(" [HANDSHAKE] Recibiendo credenciales...");

        String lineaIP     = entradaCliente.readLine();   // "IP:127.0.0.1"
        String lineaPuerto = entradaCliente.readLine();   // "PUERTO:5000"
        String lineaNombre = entradaCliente.readLine();   // "USUARIO:Juan"

        if (lineaIP == null || lineaPuerto == null || lineaNombre == null) {
            throw new IOException("Credenciales incompletas.");
        }

        String ipCliente     = lineaIP.split(":")[1].trim();
        String puertoCliente = lineaPuerto.split(":")[1].trim();
        nombreCliente        = lineaNombre.split(":")[1].trim();

        System.out.println(" ✔ IP cliente   : " + ipCliente);
        System.out.println(" ✔ Puerto       : " + puertoCliente);
        System.out.println(" ✔ Usuario      : " + nombreCliente);
        System.out.println("──────────────────────────────────────────");

        // Confirmar conexión al cliente
        salidaCliente.println("SERVIDOR:OK:Bienvenido " + nombreCliente
                              + ", conexión establecida con el servidor.");
    }

    // ── Hilo: escucha mensajes entrantes del cliente ──────────
    private void escucharCliente() {
        try {
            String mensaje;
            while ((mensaje = entradaCliente.readLine()) != null) {
                if (mensaje.equalsIgnoreCase("salir")) {
                    System.out.println("\n [INFO] " + nombreCliente + " ha cerrado la sesión.");
                    cerrarConexion();
                    System.exit(0);
                }
                System.out.println(" [" + hora() + "] " + nombreCliente + " → " + mensaje);
            }
        } catch (IOException e) {
            System.out.println("\n [INFO] El cliente se desconectó.");
        }
    }

    // ── Bucle: el servidor escribe y envía mensajes ───────────
    private void enviarMensajes() throws IOException {
        String linea;
        System.out.print(" [Servidor] → ");
        while ((linea = entradaConsola.readLine()) != null) {
            if (linea.equalsIgnoreCase("salir")) {
                salidaCliente.println("salir");
                System.out.println(" [INFO] Servidor cerró la sesión.");
                break;
            }
            salidaCliente.println(linea);
            System.out.print(" [Servidor] → ");
        }
    }

    // ── Cierra todos los recursos de red ──────────────────────
    private void cerrarConexion() {
        try {
            if (entradaCliente  != null) entradaCliente.close();
            if (salidaCliente   != null) salidaCliente.close();
            if (clienteSocket   != null) clienteSocket.close();
            if (serverSocket    != null) serverSocket.close();
        } catch (IOException e) {
            System.err.println("[ERROR] Al cerrar recursos: " + e.getMessage());
        }
    }

    // ── Utilidad: hora actual formateada ──────────────────────
    private String hora() {
        return new SimpleDateFormat("HH:mm:ss").format(new Date());
    }
}
