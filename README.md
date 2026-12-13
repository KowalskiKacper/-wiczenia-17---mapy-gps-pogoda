# Mapy – GPS i pogoda

Aplikacja mobilna na Androida wykonana w ramach ćwiczenia 17 z programowania aplikacji mobilnych.

## Funkcjonalności

- Odczyt aktualnej lokalizacji GPS i historia współrzędnych.
- Mapa OpenStreetMap (CyclOSM) z markerem pozycji.
- Sprawdzanie stanu GPS i połączenia internetowego.
- Wysyłanie współrzędnych przez SMS i udostępnianie wyników.
- Zapis obrazu mapy w formacie PNG.
- Wyświetlanie pogody dla aktualnej lokalizacji.
- Menu standardowe oraz NavigationRailView.

## Technologie

Java, XML, Android Studio, osmdroid, OpenWeatherMap API.

## Uruchomienie

Do działania modułu pogodowego wymagany jest własny klucz OpenWeatherMap API, zapisany w pliku `~/.gradle/gradle.properties`:

```properties
OPEN_WEATHER_API_KEY=TWÓJ_KLUCZ
```

## Autor

Kacper Kowalski