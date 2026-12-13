package com.example.mapy;

import android.Manifest;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.location.Criteria;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.preference.PreferenceManager;
import android.provider.MediaStore;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.graphics.Insets;
import androidx.core.location.LocationListenerCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.navigationrail.NavigationRailView;

import org.osmdroid.config.Configuration;
import org.osmdroid.events.MapListener;
import org.osmdroid.events.ScrollEvent;
import org.osmdroid.events.ZoomEvent;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.tileprovider.tilesource.XYTileSource;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapController;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.io.IOException;
import java.io.OutputStream;

public class MainActivity extends AppCompatActivity implements LocationListener {
    private final String[] permissions = {Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.INTERNET};

    private TextView bestprovider;
    private TextView longitude;
    private TextView latitude;
    private TextView archivaldata;
    private Criteria criteria;
    private LocationManager locationManager;
    private double latitudeD;
    private double longitudeD;
    private MapView map;
    private MapController mapController;
    SwipeRefreshLayout swipeRefreshLayout;
    private TextView text_network;
    private TextView text_gps;

    private final ActivityResultLauncher<String[]> requestMultiplePermissionsLauncher = registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
        if (Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_FINE_LOCATION)) || Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_COARSE_LOCATION))) {
            startLocationUpdates();
        }
    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        setSupportActionBar(findViewById(R.id.toolbar));
        NavigationRailView navigationRail = findViewById(R.id.navigation_rail);
        navigationRail.setOnItemSelectedListener(this::onOptionsItemSelected);

        Context context = getApplicationContext();
        Configuration.getInstance().load(context, PreferenceManager.getDefaultSharedPreferences(context));

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (view, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        bestprovider = findViewById(R.id.bestprovider);
        longitude = findViewById(R.id.longitude);
        latitude = findViewById(R.id.latitude);
        archivaldata = findViewById(R.id.archival_data);

        criteria = new Criteria();
        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);

        map = findViewById(R.id.osm);

        XYTileSource cyclOSM = new XYTileSource(
                "CyclOSM",
                0, 20, 256, ".png",
                new String[]{
                        "https://a.tile-cyclosm.openstreetmap.fr/cyclosm/",
                        "https://b.tile-cyclosm.openstreetmap.fr/cyclosm/",
                        "https://c.tile-cyclosm.openstreetmap.fr/cyclosm/"
                },
                "© OpenStreetMap contributors, CyclOSM"
        );
        map.setTileSource(cyclOSM);
        map.setBuiltInZoomControls(true);
        map.setMultiTouchControls(true);
        mapController = (MapController) map.getController();
        mapController.setZoom(16);

        map.setMapListener(new MapListener() {
            @Override
            public boolean onScroll(ScrollEvent event) {
                Log.i("GPSA", "onScroll()");
                return false;
            }

            @Override
            public boolean onZoom(ZoomEvent event) {
                Log.i("GPSA", "onZoom()");
                return false;
            }
        });

        startLocationUpdates();

        swipeRefreshLayout = findViewById(R.id.refreshLayout);
        text_network = findViewById(R.id.text_network);
        text_gps = findViewById(R.id.text_gps);

        swipeRefreshLayout.setOnRefreshListener(() -> {
            swipeRefreshLayout.setRefreshing(false);
            checkConnections();
            locationManager.removeUpdates(this);
            startLocationUpdates();
        });

        swipeRefreshLayout.setColorSchemeColors(Color.YELLOW);
        checkConnections();
    }

    private void startLocationUpdates() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestMultiplePermissionsLauncher.launch(permissions);
            return;
        }

        String bp = locationManager.getBestProvider(criteria, true);
        Log.i("AN", "onCreate: " + bp);
        bestprovider.setText("Best provider: " + bp);

        if (bp != null) {
            Location location = locationManager.getLastKnownLocation(bp);
            if (location != null) {
                updateMap(location);
            }

            locationManager.requestLocationUpdates(bp, 1000, 1, this);
        }
    }

    private void updateMap(Location location) {
        latitudeD = location.getLatitude();
        longitudeD = location.getLongitude();

        latitude.setText(String.format("Latitude: %.6f", latitudeD));
        longitude.setText(String.format("Longitude: %.6f", longitudeD));
        archivaldata.setText(String.format("%s %.6f   :   %.6f\n", archivaldata.getText(), latitudeD, longitudeD));

        GeoPoint geoPoint = new GeoPoint(location.getLatitude(), location.getLongitude());
        mapController.setCenter(geoPoint);
        mapController.animateTo(geoPoint);

        addMarkerToMap(geoPoint);
    }

    public void addMarkerToMap(GeoPoint center) {
        Marker marker = new Marker(map);
        marker.setPosition(center);
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);

        Drawable drawable = getResources().getDrawable(R.drawable.marker, null);
        Bitmap bitmap = Bitmap.createScaledBitmap(((BitmapDrawable) drawable).getBitmap(), 35, 35, true);
        drawable = new BitmapDrawable(getResources(), bitmap);
        marker.setIcon(drawable);

        map.getOverlays().clear();
        map.getOverlays().add(marker);
        map.invalidate();
        marker.setTitle("My position");
    }

    private void checkConnections() {
        boolean gps = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER);
        boolean connection = isNetworkAvailable();

        if (gps) {
            text_gps.setText("GPS ON");
            text_gps.setTextColor(Color.GREEN);
        } else {
            text_gps.setText("GPS OFF");
            text_gps.setTextColor(Color.RED);
        }

        if (connection) {
            text_network.setText("internet connect");
            text_network.setTextColor(Color.GREEN);
        } else {
            text_network.setText("no internet");
            text_network.setTextColor(Color.RED);
        }
    }

    private boolean isNetworkAvailable() {
        ConnectivityManager manager = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
        NetworkCapabilities network = manager.getNetworkCapabilities(manager.getActiveNetwork());
        return network != null && network.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    }

    private void saveMapImage() {
        View mapLayout = findViewById(R.id.map_layout);
        Bitmap bitmap = Bitmap.createBitmap(mapLayout.getWidth(), mapLayout.getHeight(), Bitmap.Config.ARGB_8888);
        mapLayout.draw(new Canvas(bitmap));

        String name = "mapa_" + System.currentTimeMillis() + ".png";

        new Thread(() -> {
            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.DISPLAY_NAME, name);
            values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
            values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES);

            Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);

            try (OutputStream output = getContentResolver().openOutputStream(uri)) {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, output);
            } catch (IOException e) {
                Log.e("AN", "Zapis mapy", e);
            }
        }).start();
    }

    @Override
    public void onLocationChanged(@NonNull Location location) {
        updateMap(location);
        Toast.makeText(this, "Location updated", Toast.LENGTH_SHORT).show();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_sms) {
            Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:"));
            intent.putExtra("sms_body", longitudeD + " " + latitudeD);
            startActivity(intent);
            return true;
        } else if (item.getItemId() == R.id.action_share) {
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("text/plain");
            intent.putExtra(Intent.EXTRA_TEXT, longitudeD + " " + latitudeD);
            startActivity(Intent.createChooser(intent, "Udostępnij wyniki"));
            return true;
        } else if (item.getItemId() == R.id.action_weather) {
            Intent intent = new Intent(this, MyWeather.class);
            intent.putExtra("latitude", latitudeD);
            intent.putExtra("longitude", longitudeD);
            startActivity(intent);
            return true;
        } else if (item.getItemId() == R.id.action_save) {
            saveMapImage();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }
}