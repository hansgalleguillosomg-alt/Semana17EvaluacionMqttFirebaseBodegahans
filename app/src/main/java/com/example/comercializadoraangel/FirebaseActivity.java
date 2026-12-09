package com.example.comercializadoraangel;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.comercializadoraangel.data.SolicitudReposicion;
import com.example.comercializadoraangel.util.SessionManager;
import com.example.comercializadoraangel.util.UiUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

/**
 * Unidad III: formulario que ENVÍA una solicitud de reposición a Firebase Realtime Database
 * y botón que CARGA las solicitudes guardadas en una lista.
 */
public class FirebaseActivity extends AppCompatActivity {

    private static final String NODO = "solicitudes_reposicion";
    private static final String DB_URL =
            "https://comercializadoraangel-3eb29-default-rtdb.firebaseio.com";

    private SessionManager session;
    private DatabaseReference ref;

    private TextInputLayout tilSku, tilProducto, tilCantidad;
    private TextInputEditText etSku, etProducto, etCantidad, etObservacion;
    private Spinner spPrioridad;
    private TextView tvEstado, tvVacio;
    private ListView lvSolicitudes;
    private final List<String> filas = new ArrayList<>();
    private ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        session = new SessionManager(this);
        if (!session.haySesion()) {
            finish();
            return;
        }

        setContentView(R.layout.activity_firebase);
        UiUtils.aplicarInsets(findViewById(R.id.main));

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setTitle("Reposición (Firebase)");

        tilSku = findViewById(R.id.tilSku);
        tilProducto = findViewById(R.id.tilProductoFb);
        tilCantidad = findViewById(R.id.tilCantidadFb);
        etSku = findViewById(R.id.etSku);
        etProducto = findViewById(R.id.etProductoFb);
        etCantidad = findViewById(R.id.etCantidadFb);
        etObservacion = findViewById(R.id.etObservacionFb);
        spPrioridad = findViewById(R.id.spPrioridad);
        tvEstado = findViewById(R.id.tvEstadoFb);
        tvVacio = findViewById(R.id.tvVacioFb);
        lvSolicitudes = findViewById(R.id.lvSolicitudes);
        MaterialButton btnEnviar = findViewById(R.id.btnEnviarFb);
        MaterialButton btnCargar = findViewById(R.id.btnCargarFb);

        ArrayAdapter<String> adPrioridad = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, new String[]{"Alta", "Media", "Baja"});
        adPrioridad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spPrioridad.setAdapter(adPrioridad);

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, filas);
        lvSolicitudes.setAdapter(adapter);

        // Se indica la URL de la base de datos de forma explícita (región: Estados Unidos)
        ref = FirebaseDatabase.getInstance(DB_URL).getReference(NODO);

        btnEnviar.setOnClickListener(v -> enviar());
        btnCargar.setOnClickListener(v -> cargar());
    }

    /** Valida el formulario y guarda una solicitud nueva (push() crea un id único). */
    private void enviar() {
        tilSku.setError(null);
        tilProducto.setError(null);
        tilCantidad.setError(null);

        String sku = UiUtils.texto(etSku);
        String producto = UiUtils.texto(etProducto);
        int cantidad;
        try {
            cantidad = Integer.parseInt(UiUtils.texto(etCantidad));
        } catch (NumberFormatException e) {
            cantidad = 0;
        }
        boolean valido = true;
        if (sku.isEmpty()) {
            tilSku.setError("Ingrese el SKU");
            valido = false;
        }
        if (producto.isEmpty()) {
            tilProducto.setError("Ingrese el nombre del producto");
            valido = false;
        }
        if (cantidad <= 0) {
            tilCantidad.setError("Ingrese una cantidad entera mayor que cero");
            valido = false;
        }
        if (!valido) {
            return;
        }

        SolicitudReposicion s = new SolicitudReposicion(sku, producto, cantidad,
                (String) spPrioridad.getSelectedItem(), UiUtils.texto(etObservacion),
                session.getUsername(), UiUtils.ahora());

        tvEstado.setText("Enviando a Firebase...");
        ref.push().setValue(s)
                .addOnSuccessListener(unused -> {
                    tvEstado.setText("Solicitud guardada en Firebase");
                    UiUtils.mensaje(findViewById(R.id.main), "Solicitud enviada correctamente");
                    etSku.setText("");
                    etProducto.setText("");
                    etCantidad.setText("");
                    etObservacion.setText("");
                })
                .addOnFailureListener(e -> tvEstado.setText("Error al enviar: " + e.getMessage()));
    }

    /** Lee UNA vez todas las solicitudes guardadas y las muestra en la lista. */
    private void cargar() {
        tvEstado.setText("Cargando desde Firebase...");
        ref.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                filas.clear();
                for (DataSnapshot hijo : snapshot.getChildren()) {
                    SolicitudReposicion s = hijo.getValue(SolicitudReposicion.class);
                    if (s != null) {
                        filas.add(0, s.producto + " (" + s.sku + ")\n"
                                + "Cantidad: " + s.cantidad + "  ·  Prioridad: " + s.prioridad + "\n"
                                + s.solicitadoPor + "  ·  " + UiUtils.fechaLegible(s.fecha)
                                + (s.observacion == null || s.observacion.isEmpty() ? "" : "\n" + s.observacion));
                    }
                }
                adapter.notifyDataSetChanged();
                tvVacio.setVisibility(filas.isEmpty() ? android.view.View.VISIBLE : android.view.View.GONE);
                tvEstado.setText("Solicitudes cargadas: " + filas.size());
            }

            @Override
            public void onCancelled(DatabaseError error) {
                tvEstado.setText("Error al cargar: " + error.getMessage());
            }
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}