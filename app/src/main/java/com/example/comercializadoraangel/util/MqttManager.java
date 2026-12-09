package com.example.comercializadoraangel.util;

import android.os.Handler;
import android.os.Looper;

import com.example.comercializadoraangel.data.ProductoItem;

import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Unidad III: cliente MQTT (Eclipse Paho) de toda la app. Es un singleton para que
 * MovimientoActivity pueda publicar una alerta de stock crítico y MqttActivity pueda mostrarla.
 * Toda la red se hace en un hilo aparte; los avisos a la pantalla llegan en el hilo principal.
 */
public final class MqttManager {

    // CAMBIE "angel" por algo propio (ej. su apellido): el broker público es compartido con todo el mundo.
    public static final String BROKER_URL = "tcp://broker.hivemq.com:1883";
    public static final String TOPIC_BASE = "comercializadoraangel/hans2026/stock";
    public static final String TOPIC_CRITICO = TOPIC_BASE + "/critico";

    public interface Listener {
        /** Estado de la conexión: "Conectado", "Desconectado", "Error: ...", etc. */
        void onEstado(String estado);

        /** Llegó un mensaje de un tópico al que estamos suscritos. */
        void onMensaje(String topic, String payload);
    }

    private static MqttManager instancia;

    public static synchronized MqttManager get() {
        if (instancia == null) {
            instancia = new MqttManager();
        }
        return instancia;
    }

    private final ExecutorService red = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<Listener> listeners = new CopyOnWriteArrayList<>();
    private final List<String> historial = new ArrayList<>(); // mensajes recibidos (más nuevo al final)
    private MqttClient client;
    private String ultimoEstado = "Desconectado";

    private MqttManager() {
    }

    public void agregarListener(Listener l) {
        listeners.add(l);
    }

    public void quitarListener(Listener l) {
        listeners.remove(l);
    }

    public String getUltimoEstado() {
        return ultimoEstado;
    }

    public synchronized List<String> getHistorial() {
        return new ArrayList<>(historial);
    }

    public boolean estaConectado() {
        return client != null && client.isConnected();
    }

    // ------------------------------ Conexión ------------------------------

    /** Conecta al bróker y se suscribe a TOPIC_BASE/#. Si ya está conectado no hace nada. */
    public void conectar() {
        red.execute(this::conectarSync);
    }

    private void conectarSync() {
        try {
            if (estaConectado()) {
                avisarEstado("Conectado a " + BROKER_URL);
                return;
            }
            avisarEstado("Conectando...");
            String clientId = "angel-" + UUID.randomUUID().toString().substring(0, 8);
            client = new MqttClient(BROKER_URL, clientId, new MemoryPersistence());
            client.setCallback(new MqttCallbackExtended() {
                @Override
                public void connectComplete(boolean reconnect, String serverURI) {
                    // Tras una reconexión automática hay que volver a suscribirse
                    try {
                        client.subscribe(TOPIC_BASE + "/#", 1);
                    } catch (Exception ignored) {
                    }
                    avisarEstado("Conectado a " + serverURI);
                }

                @Override
                public void connectionLost(Throwable cause) {
                    avisarEstado("Conexión perdida. Reintentando...");
                }

                @Override
                public void messageArrived(String topic, MqttMessage message) {
                    String texto = new String(message.getPayload(), java.nio.charset.StandardCharsets.UTF_8);
                    synchronized (MqttManager.this) {
                        historial.add(topic + "\n" + texto);
                    }
                    main.post(() -> {
                        for (Listener l : listeners) {
                            l.onMensaje(topic, texto);
                        }
                    });
                }

                @Override
                public void deliveryComplete(IMqttDeliveryToken token) {
                }
            });
            MqttConnectOptions op = new MqttConnectOptions();
            op.setCleanSession(true);
            op.setAutomaticReconnect(true);
            op.setConnectionTimeout(10);
            op.setKeepAliveInterval(30);
            client.connect(op); // al terminar, connectComplete() hace la suscripción
        } catch (Exception e) {
            avisarEstado("Error: " + e.getMessage());
        }
    }

    public void desconectar() {
        red.execute(() -> {
            try {
                if (client != null && client.isConnected()) {
                    client.disconnect();
                }
                avisarEstado("Desconectado");
            } catch (Exception e) {
                avisarEstado("Error: " + e.getMessage());
            }
        });
    }

    // ------------------------------ Publicar ------------------------------

    /** Envía un mensaje al bróker (conecta primero si hace falta). */
    public void publicar(String topic, String mensaje) {
        red.execute(() -> {
            try {
                if (!estaConectado()) {
                    conectarSync();
                }
                if (!estaConectado()) {
                    avisarEstado("No se pudo enviar: sin conexión al bróker");
                    return;
                }
                MqttMessage m = new MqttMessage(mensaje.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                m.setQos(1);
                client.publish(topic, m);
            } catch (Exception e) {
                avisarEstado("Error al publicar: " + e.getMessage());
            }
        });
    }

    /** Alerta automática: producto con stock crítico o sin stock, en texto legible. */
    public void publicarStockCritico(ProductoItem p, String usuario) {
        String titulo = p.stockActual <= 0 ? "⛔ SIN STOCK" : "⚠ STOCK CRÍTICO";
        String mensaje = titulo + ": " + p.nombre + " (SKU " + p.skuCodigo + ")\n"
                + "Quedan " + p.stockActual + " " + p.unidadMedida
                + "  ·  Mínimo: " + p.stockMinimo + "\n"
                + "Registrado por " + usuario + " el "
                + UiUtils.fechaLegible(UiUtils.ahora());
        publicar(TOPIC_CRITICO, mensaje);
    }

    private void avisarEstado(String estado) {
        ultimoEstado = estado;
        main.post(() -> {
            for (Listener l : listeners) {
                l.onEstado(estado);
            }
        });
    }
}
