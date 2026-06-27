# Requirements Document

## Introduction

RailTrack India is a native Android application that enables users to track Indian Railways trains in real time. The application provides live running status, interactive mapping of train positions, and a browsable list of currently running trains. The system integrates with the RailRadar REST API to fetch live train data and displays it using OpenStreetMap for visualization.

## Glossary

- **Application**: The RailTrack India Android mobile application
- **User**: A person using the RailTrack India application
- **Train_Detail_Screen**: The screen displaying comprehensive information about a specific train
- **Map_Screen**: The full-screen OpenStreetMap view showing train routes and live positions
- **Live_Trains_Screen**: The screen displaying a scrollable list of currently running trains
- **Home_Screen**: The initial screen with search functionality and recent searches
- **Repository**: The data layer component that manages API calls and local caching
- **Room_Database**: The local SQLite database for caching train status and station data
- **API_Service**: The Retrofit service interface for RailRadar API communication
- **Rate_Limiter**: Component managing API request throttling to respect quota limits
- **Train_Number**: A 5-digit identifier for Indian Railways trains
- **GeoJSON**: Geographic data format containing route coordinates and position data
- **RailRadar_API**: The external REST API providing live train tracking data (https://api.railradar.in/api/v1/)
- **API_Quota**: The 300 requests per day limit imposed by RailRadar free tier
- **Cache_TTL**: Time-to-live duration for cached data before refresh is needed
- **Delay_Status**: Train punctuality indicator (on-time, early, or delayed in minutes)
- **Route_Polyline**: Geographic line representing the train's path between stations
- **Train_Marker**: Map marker showing the current GPS position of a train
- **Station_Marker**: Map marker showing the location of a railway station
- **Search_Autocomplete**: Feature providing train/station suggestions as user types
- **Recent_Searches**: Locally stored history of user's previous train searches
- **Disclaimer_Notice**: One-time informational message about data source and app independence
- **Refresh_Interval**: Time period between automatic data updates (30-60 seconds)
- **Last_Known_Data**: Most recent cached train information when fresh data unavailable
- **osmdroid**: OpenStreetMap Android library for rendering maps without API keys
- **Material_3**: Google's latest Material Design system for Android UI components
- **Jetpack_Compose**: Android's modern declarative UI toolkit
- **Hilt**: Dependency injection framework for Android
- **BuildConfig**: Generated configuration class containing API keys from local.properties

## Requirements

### Requirement 1: Train Search and Detail Viewing

**User Story:** As a user, I want to search for any train by number or name and view its comprehensive details, so that I can access the information I need about specific trains.

#### Acceptance Criteria

1. THE Home_Screen SHALL display a search bar accepting train numbers or train names as input
2. WHEN a User types in the search bar, THE Application SHALL provide autocomplete suggestions from cached station and train data
3. WHEN a User enters a valid Train_Number, THE Application SHALL fetch live running status from the RailRadar_API
4. WHEN a User selects a train from search results, THE Application SHALL navigate to the Train_Detail_Screen
5. THE Application SHALL save each search query to Recent_Searches in the Room_Database
6. THE Home_Screen SHALL display a list of Recent_Searches below the search bar
7. WHEN a User taps a Recent_Searches entry, THE Application SHALL navigate to that train's Train_Detail_Screen
8. IF the RailRadar_API returns a "train not found" response, THEN THE Application SHALL display a clear error message indicating no train exists with that identifier
9. IF the User device has no internet connection, THEN THE Application SHALL display Last_Known_Data with a timestamp indicator if available, or show an offline message
10. THE Train_Detail_Screen SHALL display train number, name, source station, destination station, and overall Delay_Status
11. THE Train_Detail_Screen SHALL display a vertical timeline of the complete route showing scheduled versus actual arrival and departure times for each station
12. FOR EACH station in the route timeline, THE Train_Detail_Screen SHALL display platform number, distance from origin, and departed/not-yet indicator
13. THE Train_Detail_Screen SHALL display a "View on Map" button that navigates to the Map_Screen when tapped

### Requirement 2: Live Running Trains List

**User Story:** As a user, I want to browse all trains currently running live in a scrollable list, so that I can discover and monitor active trains across the network.

#### Acceptance Criteria

1. THE Live_Trains_Screen SHALL display a scrollable list of all currently running trains retrieved from the RailRadar_API
2. FOR EACH train in the list, THE Application SHALL display train number, train name, current or last station, Delay_Status, and speed if available from the API
3. THE Application SHALL color-code Delay_Status indicators with green for on-time trains and red for delayed trains
4. WHEN a User performs a pull-to-refresh gesture, THE Application SHALL fetch fresh data from the RailRadar_API and update the list
5. THE Live_Trains_Screen SHALL display a timestamp indicating when the data was last refreshed
6. WHEN a User taps a train entry in the list, THE Application SHALL navigate to that train's Train_Detail_Screen
7. IF the RailRadar_API returns no currently running trains, THEN THE Application SHALL display an empty state message
8. IF the User device has no internet connection, THEN THE Application SHALL display Last_Known_Data with a "showing cached data" indicator

### Requirement 3: Interactive Map with Live Train Positioning

**User Story:** As a user, I want to see trains plotted on an interactive map with their live GPS positions, so that I can visualize train locations and routes geographically.

#### Acceptance Criteria

1. THE Map_Screen SHALL render an interactive map using the osmdroid library
2. WHEN a User navigates to the Map_Screen for a specific train, THE Application SHALL parse GeoJSON coordinates from the RailRadar_API response
3. THE Application SHALL draw a Route_Polyline on the map connecting all stations along the train's path using GeoJSON coordinates
4. THE Application SHALL place a Train_Marker at the current GPS position provided in the GeoJSON data
5. THE Application SHALL place Station_Markers at each station location along the route
6. THE Application SHALL color the Train_Marker green for on-time trains and red for delayed trains based on Delay_Status
7. THE Application SHALL automatically center and zoom the map to fit the entire route when first loaded
8. THE Map_Screen SHALL display a floating "recenter on train" button that recenters the map on the Train_Marker when tapped
9. WHILE the Map_Screen is visible and the app is foregrounded, THE Application SHALL automatically refresh the train's live position every Refresh_Interval (30-60 seconds)
10. WHEN a User taps a Train_Marker, THE Application SHALL display an info card showing current position description, Delay_Status, speed, and last-updated timestamp
11. WHEN a User taps a Station_Marker, THE Application SHALL display an info card with the station name and scheduled arrival/departure times
12. IF the User device has no internet connection, THEN THE Application SHALL display the Last_Known_Data position with a "showing last known position" indicator
13. WHEN the Map_Screen is moved to background or screen turns off, THE Application SHALL pause automatic position refresh

### Requirement 4: API Rate Limiting and Quota Management

**User Story:** As a user, I want the app to intelligently manage API requests within the 300 requests/day limit, so that the service remains available throughout the day without exhausting the quota.

#### Acceptance Criteria

1. THE Application SHALL implement a Rate_Limiter component that tracks the count of API requests made to RailRadar_API
2. THE Rate_Limiter SHALL enforce a maximum of 300 requests per 24-hour rolling window
3. THE Repository SHALL cache all RailRadar_API responses in the Room_Database with a Cache_TTL
4. WHEN the Repository receives a data request, THE Repository SHALL return cached data if the Cache_TTL has not expired
5. WHEN the Repository receives a data request and cached data has expired, THE Repository SHALL check the Rate_Limiter before making an API call
6. IF the Rate_Limiter indicates quota is exhausted, THEN THE Repository SHALL return Last_Known_Data from the Room_Database
7. IF the Rate_Limiter indicates quota is exhausted, THEN THE Application SHALL display a clear message informing the User that the daily quota is reached and showing when it will reset
8. THE Application SHALL use a Refresh_Interval of 30-60 seconds for automatic updates to balance freshness with quota conservation
9. WHEN the Map_Screen automatic refresh is active, THE Application SHALL respect the Rate_Limiter and skip refresh attempts if quota is low
10. THE Application SHALL pause all automatic refresh operations when moved to background or when screen is off
11. FOR ALL cached responses in Room_Database, THE Application SHALL store a timestamp indicating when the data was retrieved

### Requirement 5: API Key Security and Configuration

**User Story:** As a developer, I want API keys stored securely outside the codebase, so that sensitive credentials are never committed to version control.

#### Acceptance Criteria

1. THE Application SHALL read the RailRadar API key from BuildConfig at runtime
2. THE Application build configuration SHALL load the API key from local.properties file during build
3. THE API_Service SHALL include the API key in the X-API-Key HTTP header for all RailRadar_API requests
4. THE version control repository SHALL contain a local.properties.template file with placeholder text "RAILRADAR_API_KEY=your_key_here"
5. THE version control repository .gitignore file SHALL exclude local.properties to prevent credential commits
6. THE README file SHALL contain clear instructions on obtaining a free RailRadar API key from https://railradar.in/developers
7. THE README file SHALL contain clear instructions on where to place the API key in local.properties

### Requirement 6: Offline Support and Data Caching

**User Story:** As a user, I want to see last-known train information when offline, so that I can still access useful data without an internet connection.

#### Acceptance Criteria

1. THE Room_Database SHALL cache train status data including position, delay, speed, and route information
2. THE Room_Database SHALL cache station lists for autocomplete functionality
3. FOR EACH cached data entry, THE Room_Database SHALL store a timestamp of when the data was last updated
4. WHEN the User device has no internet connection, THE Application SHALL retrieve and display Last_Known_Data from the Room_Database
5. WHEN displaying Last_Known_Data, THE Application SHALL display a prominent "Last updated: [timestamp]" indicator
6. WHEN displaying Last_Known_Data, THE Application SHALL display a visual indicator that the User is viewing offline cached data
7. THE Application SHALL display cached train positions on the Map_Screen when offline with a clear indication that position may be stale
8. IF no cached data exists for a requested train, THEN THE Application SHALL display a message indicating offline mode and no cached data available

### Requirement 7: Error Handling and Loading States

**User Story:** As a user, I want clear feedback when data is loading or when errors occur, so that I understand the application state and any issues encountered.

#### Acceptance Criteria

1. WHEN the Application is fetching data from RailRadar_API, THE Application SHALL display a loading indicator on the relevant screen
2. IF the RailRadar_API returns an HTTP error response, THEN THE Application SHALL display a user-friendly error message describing the issue
3. IF the RailRadar_API request times out, THEN THE Application SHALL display a timeout error message and offer a retry action
4. IF a train search returns no results, THEN THE Home_Screen SHALL display a "No train found" message with the searched term
5. IF the Live_Trains_Screen API call returns an empty list, THEN THE Application SHALL display an empty state message indicating no trains are currently running
6. IF the API_Quota is exhausted, THEN THE Application SHALL display a specific message indicating quota exhaustion, when quota resets, and that Last_Known_Data is being shown
7. IF network connectivity is lost during a data fetch, THEN THE Application SHALL display a network error message and fall back to Last_Known_Data if available
8. FOR ALL error states, THE Application SHALL provide a retry button or pull-to-refresh option where applicable
9. WHEN the Map_Screen cannot load map tiles due to connectivity issues, THE Application SHALL display a message indicating map data is unavailable

### Requirement 8: User Consent and Disclaimer

**User Story:** As a user, I want to be informed about data sources and app limitations, so that I understand the nature of the information being provided.

#### Acceptance Criteria

1. WHEN a User launches the Application for the first time, THE Application SHALL display a Disclaimer_Notice
2. THE Disclaimer_Notice SHALL state that train positions are crowdsourced estimates and may not be 100% accurate
3. THE Disclaimer_Notice SHALL state that the Application is independent and not affiliated with Indian Railways, IRCTC, or NTES
4. THE Disclaimer_Notice SHALL require User acknowledgment before proceeding to the Home_Screen
5. THE Application SHALL store the User's acknowledgment in local storage and not display the Disclaimer_Notice on subsequent launches
6. THE Application SHALL provide access to view the Disclaimer_Notice again from an app settings or about screen

### Requirement 9: Material 3 Design and Accessibility

**User Story:** As a user, I want the app to follow modern Android design guidelines and be accessible, so that I have a consistent, usable experience.

#### Acceptance Criteria

1. THE Application SHALL implement all UI screens using Jetpack_Compose with Material_3 components
2. THE Application SHALL support both light and dark theme modes based on system settings
3. WHERE available, THE Application SHALL use Material_3 dynamic color theming
4. THE Application SHALL provide content descriptions on all icon buttons and interactive elements for screen readers
5. THE Application SHALL use color contrast ratios meeting WCAG AA standards for text and interactive elements
6. THE Application SHALL support scalable text sizes based on system font size settings
7. THE Application SHALL use Material icons for all iconography
8. THE Train_Marker and Station_Marker on Map_Screen SHALL have sufficient size and contrast for visibility
9. THE color-coded Delay_Status indicators SHALL include text labels in addition to color to support colorblind users

### Requirement 10: Application Architecture and Testing

**User Story:** As a developer, I want a clean, testable architecture with appropriate test coverage, so that the codebase is maintainable and reliable.

#### Acceptance Criteria

1. THE Application SHALL implement MVVM architecture with separation between UI, ViewModel, Repository, and API_Service layers
2. THE Application SHALL use Hilt for dependency injection across all components
3. THE Application SHALL use Kotlin Coroutines and Flow for asynchronous operations
4. THE Application SHALL use Retrofit with OkHttp for HTTP networking
5. THE Application SHALL use kotlinx.serialization or Moshi for JSON parsing
6. THE Application SHALL generate strongly-typed Kotlin data classes from RailRadar_API JSON responses
7. THE Application SHALL include unit tests for Repository layer with fake API_Service implementations
8. THE Application SHALL include unit tests for ViewModel layer covering core business logic
9. THE Application build configuration SHALL set minSdk to 26 (Android 8.0) and targetSdk to latest stable
10. THE Application SHALL organize code into meaningful packages reflecting architectural layers
11. THE Application SHALL include inline comments only where logic is non-obvious such as Rate_Limiter implementation and GeoJSON parsing

### Requirement 11: Documentation and Setup

**User Story:** As a developer, I want clear documentation on setup and usage, so that I can quickly understand how to build and run the application.

#### Acceptance Criteria

1. THE README file SHALL contain step-by-step instructions for setting up the development environment
2. THE README file SHALL explain the 300 requests per day API_Quota limit
3. THE README file SHALL explain how the Application respects the API_Quota through caching and rate limiting
4. THE README file SHALL list all major libraries and frameworks used in the Application
5. THE README file SHALL include instructions on how to obtain a free RailRadar API key from https://railradar.in/developers
6. THE README file SHALL include instructions on where to place the API key in local.properties file
7. THE README file SHALL include the format for the API key entry in local.properties (RAILRADAR_API_KEY=your_key_here)
8. THE README file SHALL explain that no Google Maps API key is required since the Application uses osmdroid

### Requirement 12: Permission Handling

**User Story:** As a user, I want the app to request only necessary permissions, so that my privacy is respected.

#### Acceptance Criteria

1. THE Application SHALL request INTERNET permission in the Android manifest
2. THE Application SHALL NOT request location permissions unless a "trains near me" feature is implemented
3. THE Application SHALL request ACCESS_NETWORK_STATE permission to detect offline state
4. IF location-based features are added in the future, THEN THE Application SHALL request location permissions at runtime with clear justification
5. THE Application SHALL function fully without requiring any runtime permissions from the User
