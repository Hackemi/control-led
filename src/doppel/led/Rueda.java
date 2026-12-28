package doppel.led;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.drawable.Drawable;
import android.view.MotionEvent;
import android.view.View;

/** Anillo con los colores del mando, anillo interior con los blancos y encendido en el centro. */
class Rueda extends View {
    interface Oyente {
        void color(int posicion);
        void encendido();
    }

    private static final int NADA = 0, COLOR = 1, BLANCO = 2, CENTRO = 3;

    private final int[] colores, blancos, rgb;
    private final int acento;
    private final Oyente oyente;
    private final Drawable icono;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int elegido, zona;

    /** rgb: color en pantalla de cada tecla; colores y blancos: posiciones de tecla en orden de giro. */
    Rueda(Context c, int[] colores, int[] blancos, int[] rgb, int acento, int elegido, Oyente oyente) {
        super(c);
        this.colores = colores;
        this.blancos = blancos;
        this.rgb = rgb;
        this.acento = acento;
        this.elegido = elegido;
        this.oyente = oyente;
        icono = c.getDrawable(R.drawable.encendido).mutate();
        icono.setTint(Color.luminance(acento) > 0.4f ? Color.BLACK : Color.WHITE);
        setContentDescription("Rueda de color. Toca para encender o apagar");
        setOnClickListener(v -> oyente.encendido());
    }

    void elegir(int i) {
        elegido = i;
        invalidate();
    }

    private float radio() {
        return Math.min(getWidth(), getHeight()) * 0.45f;
    }

    @Override
    protected void onDraw(Canvas c) {
        float x = getWidth() / 2f, y = getHeight() / 2f, r = radio();
        int actual = rgb[elegido];

        p.setStyle(Paint.Style.FILL);
        p.setColor(Color.BLACK);
        p.setShader(new RadialGradient(x, y, r * 1.1f, new int[]{actual & 0xFFFFFF, actual & 0x99FFFFFF, actual & 0xFFFFFF},
            new float[]{0.65f, 0.86f, 1}, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, r * 1.1f, p);

        int[] giro = new int[colores.length + 1];
        for (int i = 0; i < giro.length; i++) giro[i] = rgb[colores[i % colores.length]];
        SweepGradient s = new SweepGradient(x, y, giro, null);
        Matrix m = new Matrix();
        m.setRotate(-90, x, y);
        s.setLocalMatrix(m);
        p.setShader(s);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(r * 0.27f);
        c.drawCircle(x, y, r * 0.84f, p);
        p.setShader(null);

        p.setStrokeWidth(r * 0.14f);
        float paso = 360f / blancos.length, hueco = blancos.length > 1 ? 5 : 0;
        for (int i = 0; i < blancos.length; i++) {
            p.setColor(rgb[blancos[i]]);
            c.drawArc(x - r * 0.57f, y - r * 0.57f, x + r * 0.57f, y + r * 0.57f,
                i * paso - 90 - paso / 2 + hueco / 2, paso - hueco, false, p);
        }

        marca(c, colores, r * 0.84f, r * 0.15f);
        marca(c, blancos, r * 0.57f, r * 0.10f);

        p.setStyle(Paint.Style.FILL);
        p.setColor(acento);
        c.drawCircle(x, y, r * (zona == CENTRO ? 0.35f : 0.39f), p);
        int t = Math.round(r * 0.19f);
        icono.setBounds((int) x - t, (int) y - t, (int) x + t, (int) y + t);
        icono.draw(c);
    }

    private void marca(Canvas c, int[] anillo, float distancia, float tam) {
        for (int i = 0; i < anillo.length; i++) {
            if (anillo[i] != elegido) continue;
            double a = 2 * Math.PI * i / anillo.length;
            float x = getWidth() / 2f + (float) Math.sin(a) * distancia;
            float y = getHeight() / 2f - (float) Math.cos(a) * distancia;
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF15151D);
            c.drawCircle(x, y, tam * 1.25f, p);
            p.setColor(Color.WHITE);
            c.drawCircle(x, y, tam * 1.12f, p);
            p.setColor(rgb[elegido]);
            c.drawCircle(x, y, tam * 0.85f, p);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float dx = e.getX() - getWidth() / 2f, dy = e.getY() - getHeight() / 2f;
        double d = Math.hypot(dx, dy) / radio();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                zona = d < 0.45 ? CENTRO : d < 0.68 ? BLANCO : d < 1.05 ? COLOR : NADA;
                if (zona == NADA) return false;
                getParent().requestDisallowInterceptTouchEvent(true);
                if (zona == CENTRO) invalidate();
                else mover(dx, dy, true);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (zona == COLOR || zona == BLANCO) mover(dx, dy, false);
                return true;
            case MotionEvent.ACTION_UP:
                if (zona == CENTRO && d < 0.45) performClick();
                // sigue: soltar y cancelar limpian igual
            case MotionEvent.ACTION_CANCEL:
                zona = NADA;
                invalidate();
                return true;
        }
        return true;
    }

    private void mover(float dx, float dy, boolean siempre) {
        int[] anillo = zona == COLOR ? colores : blancos;
        int i = anillo[Codigos.sector(dx, dy, anillo.length)];
        if (i != elegido || siempre) oyente.color(i);
    }
}
