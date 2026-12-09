package com.example.mapy;

import android.os.AsyncTask;
import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import org.json.JSONException;
import org.json.JSONObject;
//import org.osmdroid.library.BuildConfig;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.SimpleTimeZone;
import java.util.TimeZone;

public class MyWeather extends AppCompatActivity {
    private static final String MY_API = BuildConfig.OPEN_WEATHER_API_KEY;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_weather);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.weather), (view, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        double latitude = getIntent().getDoubleExtra("latitude", 0);
        double longitude = getIntent().getDoubleExtra("longitude", 0);
        new WeatherTask().execute(String.valueOf(latitude), String.valueOf(longitude));
    }

    private class WeatherTask extends AsyncTask<String, Void, String> {
        @Override
        protected String doInBackground(String... args) {
            try {
                String response = HttpRequest.excuteGet("https://api.openweathermap.org/data/2.5/weather?lat=" + args[0] + "&lon=" + args[1] + "&units=metric&appid=" + MY_API);
                return response;
            } catch (IOException e) {
                Log.e("AN", "Pobieranie pogody", e);
                return null;
            }
        }

        @Override
        protected void onPostExecute(String response) {
            if (response == null) {
                return;
            }

            try {
                JSONObject data = new JSONObject(response);
                JSONObject main = data.getJSONObject("main");
                JSONObject sys = data.getJSONObject("sys");
                JSONObject wind = data.getJSONObject("wind");
                JSONObject weather = data.getJSONArray("weather").getJSONObject(0);
                TimeZone zone = new SimpleTimeZone(data.getInt("timezone") * 1000, "Weather");

                TextView city = findViewById(R.id.weather_city);
                TextView updated = findViewById(R.id.weather_updated);
                TextView description = findViewById(R.id.weather_description);
                TextView temperature = findViewById(R.id.weather_temperature);
                TextView range = findViewById(R.id.weather_range);
                TextView sunrise = findViewById(R.id.weather_sunrise);
                TextView sunset = findViewById(R.id.weather_sunset);
                TextView windText = findViewById(R.id.weather_wind);
                TextView pressure = findViewById(R.id.weather_pressure);
                TextView humidity = findViewById(R.id.weather_humidity);

                city.setText(data.getString("name") + ", " + sys.getString("country"));
                updated.setText("Updated at: " + formatTime(data.getLong("dt"), "dd/MM/yyyy hh:mm a", zone));
                description.setText(weather.getString("description"));
                temperature.setText(main.getDouble("temp") + "°C");
                range.setText("Min Temp: " + main.getDouble("temp_min") + "°C    |    Max Temp: " + main.getDouble("temp_max") + "°C");
                sunrise.setText("Sunrise\n" + formatTime(sys.getLong("sunrise"), "hh:mm a", zone));
                sunset.setText("Sunset\n" + formatTime(sys.getLong("sunset"), "hh:mm a", zone));
                windText.setText("Wind\n" + wind.getDouble("speed") + " m/s");
                pressure.setText("Pressure\n" + main.getInt("pressure") + " hPa");
                humidity.setText("Humidity\n" + main.getInt("humidity") + "%");
            } catch (JSONException e) {
                Log.e("AN", "Odczyt danych pogody", e);
            }
        }
    }

    private String formatTime(long seconds, String pattern, TimeZone zone) {
        SimpleDateFormat format = new SimpleDateFormat(pattern, Locale.getDefault());
        format.setTimeZone(zone);
        return format.format(new Date(seconds * 1000L));
    }
}