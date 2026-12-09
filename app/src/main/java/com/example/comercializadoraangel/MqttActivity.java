package com.example.comercializadoraangel;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.comercializadoraangel.util.MqttManager;
import com.example.comercializadoraangel.util.SessionManager;
import com.example.comercializadoraangel.util.UiUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

/**
 * Unidad III: formulario para ENVIAR un mensaje a un bróker MQTT y lista de mensajes RECIBIDOS.
 * Aquí también aparecen las alertas automáticas de stock crítico que publica MovimientoActivity.
 */
public class MqttActivity extends AppCompatActivity implements MqttManager.Listener {

    private final MqttManager mqtt = MqttManager.get();
    private TextInputLayout tilTopic, tilMensaje;
    private TextInputEditText etTopic, etMensaje;
    private TextView tvEstado;
    private final List<String> recibidos = new ArrayList<>();
    private ArrayAdapter<String> adapter;
    private ListView lvRecibidos;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        if (!new SessionManager(this).haySesion()) {
            finish();
            return;
        }

        setContentView(R.layout.activity_mqtt);
        UiUtils.aplicarInsets(findViewById(R.id.main));

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setTitle("Alertas de stock (MQTT)");

        tilTopic = findViewById(R.id.tilTopic);
        tilMensaje = findViewById(R.id.tilMensajeMqtt);
        etTopic = findViewById(R.id.etTopic);
        etMensaje = findViewById(R.id.etMensajeMqtt);
        tvEstado = findViewById(R.id.tvEstadoMqtt);
        lvRecibidos = findViewById(R.id.lvRecibidos);
        MaterialButton btnConectar = findViewById(R.id.btnConectar);
        MaterialButton btnEnviar = findViewById(R.id.btnEnviarMqtt);

        etTopic.setText(MqttManager.TOPIC_CRITICO);
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, recibidos);
        lvRecibidos.setAdapter(adapter);

        btnConectar.setOnClickListener(v -> {
            if (mqtt.estaConectado()) {
                mqtt.desconectar();
            } else {
                mqtt.conectar();
            }
        });
        btnEnviar.setOnClickListener(v -> enviar());
    }

    private void enviar() {
        tilTopic.setError(null);
        tilMensaje.setError(null);
        String topic = UiUtils.texto(etTopic);
        String mensaje = UiUtils.texto(etMensaje);
        boolean valido = true;
        if (topic.isEmpty()) {
            tilTopic.setError("Ingrese el tópico");
            valido = false;
        }
        if (mensaje.isEmpty()) {
            tilMensaje.setError("Escriba el mensaje");
            valido = false;
        }
        if (!valido) {
            return;
        }
        mqtt.publicar(topic, mensaje); // el bróker nos devuelve el mensaje porque estamos suscritos
        etMensaje.setText("");
    }

    @Override
    protected void onStart() {
        super.onStart();
        mqtt.agregarListener(this);
        // Recupera lo recibido mientras la pantalla estaba cerrada
        recibidos.clear();
        List<String> hist = mqtt.getHistorial();
        for (int i = hist.size() - 1; i >= 0; i--) {
            recibidos.add(hist.get(i));
        }
        adapter.notifyDataSetChanged();
        tvEstado.setText(mqtt.getUltimoEstado());
        mqtt.conectar(); // si ya estaba conectado no hace nada
    }

    @Override
    protected void onStop() {
        super.onStop();
        mqtt.quitarListener(this);
    }

    @Override
    public void onEstado(String estado) {
        tvEstado.setText(estado);
    }

    @Override
    public void onMensaje(String topic, String payload) {
        recibidos.add(0, topic + "\n" + payload);
        adapter.notifyDataSetChanged();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
