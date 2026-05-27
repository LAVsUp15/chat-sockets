import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Scanner;

/**
 * ============================================================
 *  CLIENTE DE CHAT BIDIRECCIONAL - SOCKETS TCP EN JAVA
 *  Se conecta al servidor en 127.0.0.1:5000
 * ============================================================
 */
public class Cliente {

    // ── Configuración de red (no olvides debe coincidir con Servidor) ────
    private static final String IP_SERVIDOR = "127.0.0.1";
    private static final int    PUERTO      = 5000;

    // ── Recursos de sesión ────────────────────────────────────
    private Socket         socket;
    private BufferedReader entradaServidor;
    private PrintWriter    salidaServidor;
    private BufferedReader entradaConsola;
    private String         nombreUsuario;

    // ─────────────────────────────────────────────────────────
    public static void main(String[] args) {
        new Cliente().iniciar();
    }

    // ── Arranque del cliente ──────────────────────────────────
    public void iniciar() {
        System.out.println("╔══════════════════════════════════════════╗");
        System.out.println("║      CLIENTE DE CHAT  - SOCKETS TCP      ║");
        System.out.println("╚══════════════════════════════════════════╝");

        entradaConsola = new BufferedReader(new InputStreamReader(System.in));

        // 1. Solicitar credenciales al usuario por consola
        pedirCredenciales();

        System.out.println("\n [INFO] Conectando a " + IP_SERVIDOR + ":" + PUERTO + " ...");

        try {
            // 2. Crear socket y conectar al servidor
            socket          = new Socket(IP_SERVIDOR, PUERTO);
            entradaServidor = new BufferedReader(
                                  new InputStreamReader(socket.getInputStream()));
            salidaServidor  = new PrintWriter(socket.getOutputStream(), true);

            // 3. Enviar credenciales al servidor (handshake)
            enviarCredenciales();

            // 4. Esperar confirmación del servidor
            String confirmacion = entradaServidor.readLine();
            if (confirmacion != null && confirmacion.startsWith("SERVIDOR:OK")) {
                String mensaje = confirmacion.split(":", 3)[2];
                System.out.println(" ✔ " + mensaje);
            }

            System.out.println("\n [INFO] Chat iniciado. Escribe tu mensaje y presiona ENTER.");
            System.out.println(" [INFO] Escribe 'salir' para terminar la sesión.\n");
            System.out.println("──────────────────────────────────────────");

            // 5. Hilo que escucha mensajes del servidor
            Thread hiloEscucha = new Thread(this::escucharServidor);
            hiloEscucha.setDaemon(true);
            hiloEscucha.start();

            // 6. Bucle principal: el cliente escribe mensajes
            enviarMensajes();

        } catch (ConnectException e) {
            System.err.println("\n [ERROR] No se pudo conectar al servidor.");
            System.err.println("         Asegúrese de que el Servidor esté corriendo.");
        } catch (IOException e) {
            System.err.println("[ERROR] " + e.getMessage());
        } finally {
            cerrarConexion();
        }
    }

    // ── Pedir nombre de usuario y mostrar datos de conexión ───
    private void pedirCredenciales() {
        Scanner sc = new Scanner(System.in);
        System.out.println("──────────────────────────────────────────");
        System.out.print(" Ingrese su nombre de usuario: ");
        nombreUsuario = sc.nextLine().trim();
        if (nombreUsuario.isEmpty()) nombreUsuario = "Anónimo";

        System.out.println("──────────────────────────────────────────");
        System.out.println(" Datos de conexión:");
        System.out.println("   IP del servidor : " + IP_SERVIDOR);
        System.out.println("   Puerto          : " + PUERTO);
        System.out.println("   Usuario         : " + nombreUsuario);
        System.out.println("──────────────────────────────────────────");
    }

    // ── Enviar credenciales al servidor (protocolo handshake) ─
    private void enviarCredenciales() {
        salidaServidor.println("IP:"      + IP_SERVIDOR);
        salidaServidor.println("PUERTO:"  + PUERTO);
        salidaServidor.println("USUARIO:" + nombreUsuario);
    }

    // ── Hilo: escucha mensajes entrantes del servidor ─────────
    private void escucharServidor() {
        try {
            String mensaje;
            while ((mensaje = entradaServidor.readLine()) != null) {
                if (mensaje.equalsIgnoreCase("salir")) {
                    System.out.println("\n [INFO] El servidor cerró la sesión.");
                    cerrarConexion();
                    System.exit(0);
                }
                System.out.println(" [" + hora() + "] Servidor → " + mensaje);
                System.out.print(" [" + nombreUsuario + "] → ");
            }
        } catch (IOException e) {
            System.out.println("\n [INFO] El servidor se desconectó.");
        }
    }

    // ── Bucle: el cliente escribe y envía mensajes ─────────────
    private void enviarMensajes() throws IOException {
        String linea;
        System.out.print(" [" + nombreUsuario + "] → ");
        while ((linea = entradaConsola.readLine()) != null) {
            if (linea.equalsIgnoreCase("salir")) {
                salidaServidor.println("salir");
                System.out.println(" [INFO] Has cerrado la sesión.");
                break;
            }
            salidaServidor.println(linea);
            System.out.print(" [" + nombreUsuario + "] → ");
        }
    }

    // ── Cierra todos los recursos de red ──────────────────────
    private void cerrarConexion() {
        try {
            if (entradaServidor != null) entradaServidor.close();
            if (salidaServidor  != null) salidaServidor.close();
            if (socket          != null) socket.close();
        } catch (IOException e) {
            System.err.println("[ERROR] Al cerrar recursos: " + e.getMessage());
        }
    }

    // ── Utilidad: hora actual formateada ──────────────────────
    private String hora() {
        return new SimpleDateFormat("HH:mm:ss").format(new Date());
    }
}
