package com.example.lab5variant3;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

public class MainActivity extends Activity implements SensorEventListener {

    private SensorManager sensorManager;
    private Sensor accelerometer;

    private TextView valuesTextView;
    private TextView resultTextView;
    private LevelView levelView;

    private float zeroPitch = 0f;
    private float zeroRoll = 0f;

    private float currentPitch = 0f;
    private float currentRoll = 0f;
    private float currentX = 0f;
    private float currentY = 0f;
    private float currentZ = 0f;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        createInterface();

        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) {
            accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        }

        if (accelerometer == null) {
            resultTextView.setText("Акселерометр не знайдено на цьому пристрої.");
        } else {
            resultTextView.setText("Датчик готовий. Дані будуть оновлюватися автоматично.");
        }
    }

    private void createInterface() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 36, 24, 24);
        root.setBackgroundColor(Color.WHITE);

        TextView title = new TextView(this);
        title.setText("Лабораторна робота №5. Варіант 3");
        title.setTextSize(22);
        title.setTextColor(Color.rgb(35, 35, 35));
        title.setGravity(Gravity.CENTER);
        root.addView(title, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        TextView subtitle = new TextView(this);
        subtitle.setText("Будівельний рівень на основі акселерометра");
        subtitle.setTextSize(16);
        subtitle.setTextColor(Color.rgb(90, 90, 90));
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, 8, 0, 24);
        root.addView(subtitle);

        valuesTextView = new TextView(this);
        valuesTextView.setTextSize(16);
        valuesTextView.setTextColor(Color.rgb(50, 50, 50));
        valuesTextView.setText("X: 0.00\nY: 0.00\nZ: 0.00");
        root.addView(valuesTextView);

        resultTextView = new TextView(this);
        resultTextView.setTextSize(17);
        resultTextView.setTextColor(Color.rgb(30, 80, 30));
        resultTextView.setPadding(0, 18, 0, 18);
        resultTextView.setText("Очікування даних з датчика...");
        root.addView(resultTextView);

        levelView = new LevelView(this);
        LinearLayout.LayoutParams levelParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                650
        );
        levelParams.setMargins(0, 10, 0, 20);
        root.addView(levelView, levelParams);

        Button zeroButton = new Button(this);
        zeroButton.setText("Калібрувати нуль");
        zeroButton.setOnClickListener(v -> {
            zeroPitch = currentPitch;
            zeroRoll = currentRoll;
            resultTextView.setText("Нуль відкалібровано. Поточне положення прийнято як рівне.");
        });
        root.addView(zeroButton, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        Button resetButton = new Button(this);
        resetButton.setText("Скинути калібрування");
        resetButton.setOnClickListener(v -> {
            zeroPitch = 0f;
            zeroRoll = 0f;
            resultTextView.setText("Калібрування скинуто.");
        });
        root.addView(resetButton, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (sensorManager != null && accelerometer != null) {
            sensorManager.registerListener(
                    this,
                    accelerometer,
                    SensorManager.SENSOR_DELAY_UI
            );
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() != Sensor.TYPE_ACCELEROMETER) {
            return;
        }

        currentX = event.values[0];
        currentY = event.values[1];
        currentZ = event.values[2];

        currentPitch = (float) Math.toDegrees(Math.atan2(currentY,
                Math.sqrt(currentX * currentX + currentZ * currentZ)));
        currentRoll = (float) Math.toDegrees(Math.atan2(-currentX, currentZ));

        float displayPitch = currentPitch - zeroPitch;
        float displayRoll = currentRoll - zeroRoll;

        valuesTextView.setText(String.format(
                Locale.US,
                "Дані акселерометра:\nX: %.2f м/с²\nY: %.2f м/с²\nZ: %.2f м/с²",
                currentX, currentY, currentZ
        ));

        String status;
        double deviation = Math.sqrt(displayPitch * displayPitch + displayRoll * displayRoll);

        if (deviation < 2.0) {
            status = "Поверхня майже рівна";
        } else if (deviation < 8.0) {
            status = "Є невеликий нахил";
        } else {
            status = "Сильний нахил";
        }

        resultTextView.setText(String.format(
                Locale.US,
                "Оброблені дані:\nКут по осі X: %.1f°\nКут по осі Y: %.1f°\nСтан: %s",
                displayPitch, displayRoll, status
        ));

        levelView.setAngles(displayPitch, displayRoll);
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // Для цієї лабораторної роботи додаткова обробка точності не потрібна.
    }

    public static class LevelView extends View {

        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bubblePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint centerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        private float pitch = 0f;
        private float roll = 0f;

        public LevelView(Context context) {
            super(context);

            borderPaint.setColor(Color.rgb(60, 60, 60));
            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(5);

            gridPaint.setColor(Color.rgb(180, 180, 180));
            gridPaint.setStyle(Paint.Style.STROKE);
            gridPaint.setStrokeWidth(2);

            bubblePaint.setColor(Color.rgb(76, 175, 80));
            bubblePaint.setStyle(Paint.Style.FILL);

            centerPaint.setColor(Color.rgb(244, 67, 54));
            centerPaint.setStyle(Paint.Style.STROKE);
            centerPaint.setStrokeWidth(4);

            textPaint.setColor(Color.rgb(40, 40, 40));
            textPaint.setTextSize(36);
            textPaint.setTextAlign(Paint.Align.CENTER);
        }

        public void setAngles(float pitchValue, float rollValue) {
            pitch = pitchValue;
            roll = rollValue;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);

            int width = getWidth();
            int height = getHeight();

            int size = Math.min(width, height) - 40;
            int cx = width / 2;
            int cy = height / 2;
            int radius = size / 2;

            canvas.drawColor(Color.rgb(245, 245, 245));

            canvas.drawCircle(cx, cy, radius, borderPaint);
            canvas.drawCircle(cx, cy, radius / 2f, gridPaint);
            canvas.drawLine(cx - radius, cy, cx + radius, cy, gridPaint);
            canvas.drawLine(cx, cy - radius, cx, cy + radius, gridPaint);

            canvas.drawCircle(cx, cy, 45, centerPaint);

            float maxAngle = 45f;
            float limitedRoll = Math.max(-maxAngle, Math.min(maxAngle, roll));
            float limitedPitch = Math.max(-maxAngle, Math.min(maxAngle, pitch));

            float bubbleX = cx + (limitedRoll / maxAngle) * radius;
            float bubbleY = cy + (limitedPitch / maxAngle) * radius;

            canvas.drawCircle(bubbleX, bubbleY, 35, bubblePaint);

            canvas.drawText("Рівень", cx, 45, textPaint);
            canvas.drawText("Бульбашка має бути в центрі", cx, height - 25, textPaint);
        }
    }
}
