# RailTrack India

RailTrack India is a native Android application that lets users track Indian Railways trains in real time. Built with modern Android development practices, it allows users to search for any train, view its live running status, browse all currently running trains, and view interactive maps with live GPS locations plotted along train routes.

## Features

- **Home / Search**: Search for any 5-digit train number or train name with autocomplete. Recent searches are saved locally.
- **Live Trains**: View a scrollable list of all trains currently running live across the country, showing their current status, delay, and speed.
- **Train Detail**: View a comprehensive status timeline showing scheduled versus actual arrival/departure times, platform numbers, and distance covered.
- **Map View**: Interactive map built with `osmdroid` (free, no API keys) that draws the train's route polyline and plots its live GPS location.
- **Rate Limit Aware**: Intelligently limits API requests to stay within the free Sandbox tier (300 req/day). Falls back to cached data gracefully.
- **Offline Mode**: Shows the last-cached status with a "last updated" timestamp when offline or when the quota is exhausted.

## Tech Stack

- **Language:** Kotlin
- **Minimum SDK:** 26 (Android 8.0)
- **UI:** Jetpack Compose (Material 3)
- **Architecture:** MVVM + Repository Pattern
- **Asynchrony:** Kotlin Coroutines & Flow
- **Networking:** Retrofit + OkHttp + kotlinx.serialization
- **Local Storage:** Room Database (Caching)
- **Dependency Injection:** Dagger Hilt
- **Maps:** `osmdroid` (OpenStreetMap)

## Setup & Build Instructions

1. **Clone the Repository**
   ```bash
   git clone https://github.com/your-username/railgaadi.git
   ```

2. **Get a RailRadar API Key**
   - The app uses the RailRadar REST API.
   - Go to [railradar.in/developers](https://railradar.in/developers) and sign up for a free Sandbox tier account to get an API key.
   - The Sandbox tier provides 300 free requests per day.

3. **Configure the API Key**
   - In the root of the project, open (or create) the `local.properties` file.
   - Add your API key as follows:
     ```properties
     RAILRADAR_API_KEY=your_actual_api_key_here
     ```
   - *Note: `local.properties` is ignored by Git, ensuring your API key is never committed to the repository.*

4. **Build and Run**
   - Open the project in Android Studio.
   - Sync the Gradle project.
   - Build and run the app on an emulator or a physical device.

## API Quota & Rate Limiting

The free Sandbox tier allows a maximum of **300 requests per day**. 
To respect this limit, the app implements a robust `RateLimiter` and local caching strategy:
- Requests are intercepted, and the limit is checked before initiating a network call.
- Data is cached in a local Room database with a Time-To-Live (TTL) configuration (e.g., 5 minutes for live status, 24 hours for lookups).
- If the quota is exhausted, the app seamlessly serves the last-known cached data and displays an appropriate message.

## Disclaimer

The train positions and status data shown in this app are crowdsourced estimates retrieved via a third-party API. This app is an independent project and is **not affiliated with Indian Railways, IRCTC, or NTES**.
