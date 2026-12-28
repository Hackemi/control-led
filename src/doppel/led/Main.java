package doppel.led;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.ImageDecoder;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.hardware.ConsumerIrManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Main extends Activity {
    private static final int FONDO = 0xFF0E0E13, TECLA = 0x26FFFFFF, TENUE = 0xFFC4C4D0;
    private static final int PEDIR_FOTO = 1;
    private static final int[] ACENTOS = {0xFFD42A68, 0xFFE5484D, 0xFFF08C00, 0xFF2F9E5B, 0xFF0C8FA8, 0xFF3D63F5, 0xFF7C4DDB};

    // Posiciones en Codigos.TECLAS, por tono; las de color son las mismas en los tres mandos.
    private static final int[] COLORES = {4, 8, 12, 16, 20, 5, 9, 13, 17, 21, 10, 6, 14, 18, 22};
    private static final int[] BLANCOS_44 = {7, 15, 11, 19, 23}, BLANCOS_24 = {7};

    private final ExecutorService envios = Executors.newSingleThreadExecutor();
    private volatile int ultimoRueda;
    private ConsumerIrManager ir;
    private SharedPreferences prefs;
    private int mando, acento;
    private LinearLayout contenido, panel;
    private View velo;
    private ImageView foto;
    private Rueda rueda;
    private TextView nombreColor;
    private final View[] circulos = new View[44];

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        ir = getSystemService(ConsumerIrManager.class);
        prefs = getPreferences(MODE_PRIVATE);
        if (ir == null || !ir.hasIrEmitter())
            Toast.makeText(this, "Este teléfono no tiene emisor infrarrojo", Toast.LENGTH_LONG).show();
        dibujar();
    }

    @Override
    protected void onDestroy() {
        envios.shutdown();
        super.onDestroy();
    }

    // ---------- Pantalla ----------

    private void dibujar() {
        mando = prefs.getInt("mando", 0);
        acento = prefs.getInt("acento", ACENTOS[0]);
        boolean m44 = mando == 2, botones = prefs.getBoolean("botones", false);
        java.util.Arrays.fill(circulos, null);
        rueda = null;

        FrameLayout raiz = new FrameLayout(this);
        raiz.setBackgroundColor(FONDO);
        foto = new ImageView(this);
        foto.setScaleType(ImageView.ScaleType.CENTER_CROP);
        raiz.addView(foto, new FrameLayout.LayoutParams(-1, -1));
        velo = new View(this);
        raiz.addView(velo, new FrameLayout.LayoutParams(-1, -1));
        contenido = columna();
        contenido.setPadding(dp(16), dp(8), dp(16), dp(24));
        ScrollView s = new ScrollView(this);
        s.setFitsSystemWindows(true);
        s.setVerticalScrollBarEnabled(false);
        s.addView(contenido);
        raiz.addView(s);

        cabecera();
        int[] blancos = m44 ? BLANCOS_44 : BLANCOS_24;

        panel(null);
        LinearLayout modo = new LinearLayout(this);
        modo.setGravity(Gravity.CENTER_VERTICAL);
        nombreColor = texto("", 20, Color.WHITE);
        nombreColor.setPadding(dp(4), 0, 0, 0);
        nombreColor.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        modo.addView(nombreColor, new LinearLayout.LayoutParams(0, -2, 1));
        Button cambiar = boton(botones ? "Ver rueda" : "Ver botones", TECLA);
        cambiar.setOnClickListener(v -> {
            prefs.edit().putBoolean("botones", !botones).apply();
            dibujar();
        });
        modo.addView(cambiar, new LinearLayout.LayoutParams(dp(116), dp(48)));
        panel.addView(modo);

        if (botones) {
            fila(60, encendido(m44 ? "Encender / Apagar" : "Encender"));
            for (int i = 0; i < COLORES.length; i += 5) muestras(java.util.Arrays.copyOfRange(COLORES, i, i + 5));
            muestras(blancos);
        } else {
            int[] rgb = new int[Codigos.TECLAS[mando].length];
            for (int i = 0; i < rgb.length; i++) rgb[i] = color(i);
            rueda = new Rueda(this, COLORES, blancos, rgb, acento, 7, new Rueda.Oyente() {
                @Override
                public void color(int i) {
                    vibrar(rueda);
                    ultimoRueda = i;
                    // Al arrastrar solo se envía el color más reciente; los intermedios atrasados se saltan.
                    envios.execute(() -> {
                        if (ultimoRueda == i) transmitir(i);
                    });
                    elegir(i);
                }

                @Override
                public void encendido() {
                    enviar(rueda, 3);
                }
            });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(312));
            panel.addView(rueda, p);
        }
        fila(54, repetir(tecla(1, "−  Brillo"), 1), repetir(tecla(0, "Brillo  +"), 0), tecla(2));

        if (m44) {
            panel("Efectos");
            fila(50, tecla(39), tecla(35), tecla(40));
            fila(50, tecla(41), tecla(42), tecla(43));
            fila(50, repetir(tecla(31, "−  Velocidad"), 31), repetir(tecla(27, "Velocidad  +"), 27));
        } else {
            panel("Efectos");
            fila(50, tecla(11), tecla(15), tecla(19), tecla(23));
        }
        elegir(prefs.getInt("color", 7));
        ponerFoto();
        setContentView(raiz);
    }

    private void cabecera() {
        LinearLayout f = new LinearLayout(this);
        f.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = texto("Control LED", 24, Color.WHITE);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setPadding(dp(4), 0, 0, 0);
        f.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        Button a = boton("Fondo", 0x99202028);
        a.setContentDescription("Cambiar fondo y color de la app");
        a.setOnClickListener(v -> apariencia());
        f.addView(a, new LinearLayout.LayoutParams(dp(76), dp(48)));
        Button m = boton(Codigos.MANDOS[mando] + " ▾", 0x99202028);
        m.setContentDescription("Cambiar mando: " + Codigos.MANDOS[mando]);
        m.setOnClickListener(v -> {
            PopupMenu menu = new PopupMenu(this, v);
            for (int i = 0; i < Codigos.MANDOS.length; i++) menu.getMenu().add(0, i, i, Codigos.MANDOS[i]);
            menu.setOnMenuItemClickListener(o -> {
                prefs.edit().putInt("mando", o.getItemId()).apply();
                dibujar();
                return true;
            });
            menu.show();
        });
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(112), dp(48));
        p.setMarginStart(dp(8));
        f.addView(m, p);
        contenido.addView(f, new LinearLayout.LayoutParams(-1, dp(64)));
    }

    /** Abre una tarjeta translúcida; fila() añade en la última abierta. */
    private void panel(String titulo) {
        panel = columna();
        panel.setPadding(dp(12), dp(12), dp(12), dp(12));
        panel.setBackground(forma(0xA6121219, 26));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(6), 0, dp(6));
        contenido.addView(panel, p);
        if (titulo == null) return;
        TextView t = texto(titulo, 15, Color.WHITE);
        t.setPadding(dp(4), dp(2), 0, dp(6));
        t.setAccessibilityHeading(true);
        panel.addView(t);
    }

    private void fila(int alto, View... vistas) {
        LinearLayout f = new LinearLayout(this);
        f.setBaselineAligned(false);
        for (View v : vistas) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(alto), 1);
            p.setMargins(dp(4), dp(4), dp(4), dp(4));
            f.addView(v, p);
        }
        panel.addView(f);
    }

    private View encendido(String nombre) {
        Button k = tecla(3, nombre);
        k.setTextSize(17);
        k.setBackground(fondo(acento, 18));
        k.setTextColor(Color.luminance(acento) > 0.4f ? Color.BLACK : Color.WHITE);
        return k;
    }

    private Button tecla(int i) {
        return tecla(i, nombre(i));
    }

    private Button tecla(int i, String nombre) {
        int color = color(i);
        Button k = boton(nombre, color == 0xFF333340 ? TECLA : color);
        k.setOnClickListener(v -> enviar(v, i));
        return k;
    }

    /** Mantener pulsado repite la tecla, como en el mando físico. */
    private Button repetir(Button k, int i) {
        k.setOnLongClickListener(v -> {
            v.post(new Runnable() {
                @Override
                public void run() {
                    if (!v.isPressed() || !v.isAttachedToWindow()) return;
                    enviar(v, i);
                    v.postDelayed(this, 180);
                }
            });
            return true;
        });
        return k;
    }

    private void muestras(int[] cuales) {
        View[] v = new View[5];
        for (int i = 0; i < 5; i++) v[i] = i < cuales.length ? muestra(cuales[i]) : new View(this);
        fila(74, v);
    }

    private View muestra(int i) {
        String nombre = nombre(i);
        LinearLayout c = columna();
        c.setGravity(Gravity.CENTER);
        c.setContentDescription(nombre);
        c.setBackground(new RippleDrawable(ColorStateList.valueOf(0x44FFFFFF), null, forma(Color.WHITE, 16)));
        circulos[i] = new View(this);
        c.addView(circulos[i], new LinearLayout.LayoutParams(dp(46), dp(46)));
        TextView t = texto(nombre.replace("Blanco c", "C").replace("Blanco f", "F"), 11, TENUE);
        t.setSingleLine();
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(5), 0, 0);
        c.addView(t);
        c.setOnClickListener(v -> {
            enviar(v, i);
            elegir(i);
        });
        return c;
    }

    /** Marca el color elegido y, si no hay foto, tiñe con él el fondo. */
    private void elegir(int i) {
        if (i >= Codigos.TECLAS[mando].length || !esColor(i)) i = 7;
        prefs.edit().putInt("color", i).apply();
        nombreColor.setText(nombre(i));
        if (rueda != null) rueda.elegir(i);
        for (int n = 0; n < circulos.length; n++) {
            if (circulos[n] == null) continue;
            GradientDrawable g = forma(color(n), 23);
            if (n == i) g.setStroke(dp(4), n == 7 ? acento : Color.WHITE);
            circulos[n].setBackground(g);
            ((View) circulos[n].getParent()).setSelected(n == i);
        }
        if (!conFoto()) {
            int c = color(i);
            velo.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{c & 0x80FFFFFF, c & 0x33FFFFFF, c & 0x1AFFFFFF}));
        }
    }

    private boolean esColor(int i) {
        for (int c : COLORES) if (c == i) return true;
        for (int c : mando == 2 ? BLANCOS_44 : BLANCOS_24) if (c == i) return true;
        return false;
    }

    // ---------- Fondo y color de la app ----------

    private File archivoFoto() {
        return new File(getFilesDir(), "fondo.jpg");
    }

    private boolean conFoto() {
        return archivoFoto().exists();
    }

    private void ponerFoto() {
        if (!conFoto()) return;
        foto.setImageBitmap(BitmapFactory.decodeFile(archivoFoto().getPath()));
        oscurecer();
    }

    private void oscurecer() {
        velo.setBackgroundColor(Color.argb(prefs.getInt("oscuro", 35) * 255 / 100, 0, 0, 0));
    }

    private void apariencia() {
        LinearLayout v = columna();
        v.setPadding(dp(20), dp(12), dp(20), 0);
        AlertDialog d = new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle("Apariencia").setView(v).setPositiveButton("Listo", null).create();

        Button elegir = boton("Elegir foto de la galería", acento);
        elegir.setTextColor(Color.luminance(acento) > 0.4f ? Color.BLACK : Color.WHITE);
        elegir.setOnClickListener(x -> {
            d.dismiss();
            try {
                startActivityForResult(new Intent(MediaStore.ACTION_PICK_IMAGES).setType("image/*"), PEDIR_FOTO);
            } catch (android.content.ActivityNotFoundException e) {
                Toast.makeText(this, "No se pudo abrir la galería", Toast.LENGTH_LONG).show();
            }
        });
        v.addView(elegir, new LinearLayout.LayoutParams(-1, dp(52)));

        if (conFoto()) {
            Button quitar = boton("Quitar foto y usar el color de la luz", TECLA);
            quitar.setOnClickListener(x -> {
                d.dismiss();
                archivoFoto().delete();
                dibujar();
            });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(52));
            p.topMargin = dp(8);
            v.addView(quitar, p);
            v.addView(rotulo("Oscurecer la foto"));
            SeekBar b = new SeekBar(this);
            b.setMax(80);
            b.setProgress(prefs.getInt("oscuro", 35));
            b.setContentDescription("Oscurecer la foto");
            b.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar s, int n, boolean usuario) {
                    prefs.edit().putInt("oscuro", n).apply();
                    oscurecer();
                }

                @Override
                public void onStartTrackingTouch(SeekBar s) {
                }

                @Override
                public void onStopTrackingTouch(SeekBar s) {
                }
            });
            v.addView(b, new LinearLayout.LayoutParams(-1, dp(48)));
        }

        v.addView(rotulo("Color de la app"));
        LinearLayout f = new LinearLayout(this);
        String[] nombres = {"Rosa", "Rojo", "Naranja", "Verde", "Turquesa", "Azul", "Morado"};
        for (int i = 0; i < ACENTOS.length; i++) {
            int c = ACENTOS[i];
            FrameLayout celda = new FrameLayout(this);
            View o = new View(this);
            GradientDrawable g = forma(c, 17);
            if (c == acento) g.setStroke(dp(3), Color.WHITE);
            o.setBackground(g);
            celda.addView(o, new FrameLayout.LayoutParams(dp(34), dp(34), Gravity.CENTER));
            celda.setContentDescription(nombres[i]);
            celda.setSelected(c == acento);
            celda.setOnClickListener(x -> {
                prefs.edit().putInt("acento", c).apply();
                d.dismiss();
                dibujar();
            });
            f.addView(celda, new LinearLayout.LayoutParams(0, dp(48), 1));
        }
        v.addView(f);
        d.show();
    }

    private TextView rotulo(String s) {
        TextView t = texto(s, 14, TENUE);
        t.setPadding(0, dp(18), 0, dp(4));
        return t;
    }

    @Override
    protected void onActivityResult(int pedido, int resultado, Intent datos) {
        super.onActivityResult(pedido, resultado, datos);
        if (pedido != PEDIR_FOTO || resultado != RESULT_OK || datos == null || datos.getData() == null) return;
        Uri origen = datos.getData();
        int alto = getResources().getDisplayMetrics().heightPixels;
        new Thread(() -> {
            boolean bien = guardarFoto(origen, alto);
            runOnUiThread(() -> {
                if (isDestroyed()) return;
                if (bien) dibujar();
                else Toast.makeText(this, "No se pudo usar esa foto", Toast.LENGTH_LONG).show();
            });
        }).start();
    }

    /** Guarda una copia reducida; así el fondo sigue aunque se borre la foto original. */
    private boolean guardarFoto(Uri origen, int alto) {
        File nuevo = new File(getFilesDir(), "fondo.tmp");
        try {
            Bitmap b = ImageDecoder.decodeBitmap(ImageDecoder.createSource(getContentResolver(), origen), (dec, info, src) -> {
                dec.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                int menor = Math.max(1, Math.max(info.getSize().getWidth(), info.getSize().getHeight()) / alto);
                dec.setTargetSampleSize(menor);
            });
            try (FileOutputStream s = new FileOutputStream(nuevo)) {
                if (!b.compress(Bitmap.CompressFormat.JPEG, 90, s)) return false;
            }
            return nuevo.renameTo(archivoFoto());
        } catch (IOException | RuntimeException e) {
            nuevo.delete();
            return false;
        }
    }

    // ---------- Infrarrojo ----------

    private void enviar(View v, int i) {
        vibrar(v);
        envios.execute(() -> transmitir(i));
    }

    private void transmitir(int i) {
        try {
            ir.transmit(38000, Codigos.nec(Codigos.CODIGOS[mando][i]));
        } catch (RuntimeException e) {
            runOnUiThread(() -> Toast.makeText(this, "No se pudo enviar la señal infrarroja", Toast.LENGTH_SHORT).show());
        }
    }

    private void vibrar(View v) {
        v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
    }

    // ---------- Piezas ----------

    private String nombre(int i) {
        return Codigos.TECLAS[mando][i].split("\\|")[0];
    }

    private int color(int i) {
        return Color.parseColor("#" + Codigos.TECLAS[mando][i].split("\\|")[1]);
    }

    private Button boton(String texto, int color) {
        Button k = new Button(this);
        k.setText(texto);
        k.setAllCaps(false);
        k.setTextSize(14);
        k.setMinWidth(0);
        k.setMinimumWidth(0);
        k.setPadding(dp(4), 0, dp(4), 0);
        k.setTextColor(Color.WHITE);
        k.setBackground(fondo(color, 16));
        k.setStateListAnimator(null);
        return k;
    }

    private TextView texto(String s, int tam, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(tam);
        t.setTextColor(color);
        return t;
    }

    private LinearLayout columna() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private Drawable fondo(int color, int radio) {
        return new RippleDrawable(ColorStateList.valueOf(0x55FFFFFF), forma(color, radio), forma(Color.WHITE, radio));
    }

    private GradientDrawable forma(int color, int radio) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radio));
        return g;
    }

    private int dp(int n) {
        return Math.round(n * getResources().getDisplayMetrics().density);
    }
}
