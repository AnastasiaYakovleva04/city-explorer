package com.example.cityexplorer

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Color
import android.location.GnssStatus
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.cityexplorer.api.ApiService
import com.example.cityexplorer.api.CityDto
import com.example.cityexplorer.api.CoordinateDto
import com.example.cityexplorer.api.MapRequestDto
import com.example.cityexplorer.api.RetrofitClient
import com.example.cityexplorer.api.StreetSectionDto
import com.example.cityexplorer.database.AppDatabase
import com.example.cityexplorer.database.Street
import com.example.cityexplorer.database.StreetDao
import com.example.cityexplorer.database.StreetSection
import com.example.cityexplorer.database.StreetSectionDao
import com.example.cityexplorer.database.TrackPointDao
import com.example.cityexplorer.database.WalksHistory
import com.example.cityexplorer.extensions.showSnackbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.gson.Gson
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.GZIPInputStream

@RequiresApi(Build.VERSION_CODES.N)
class MainFragment : Fragment() {

    private lateinit var mapView: MapView
    private lateinit var cityName: TextView
    private lateinit var coveragePercent: TextView
    private lateinit var modeInfoContainer: LinearLayout
    private lateinit var modeCard: MaterialCardView
    private lateinit var modeImage: ImageView
    private lateinit var modeTitle: TextView
    private lateinit var modeDescription: TextView
    private lateinit var startWalkBtn: MaterialButton

    private var map: MapLibreMap? = null
    private var isTracking = false
    private var satellitesUsedInFix = 0

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

        if (fineGranted || coarseGranted) {
            checkGpsEnabled()
        } else {
            showPermissionDeniedSnackbar()
        }
    }

    private val gnssCallback = object : GnssStatus.Callback() {
        override fun onSatelliteStatusChanged(status: GnssStatus) {
            var count = 0
            for (i in 0 until status.satelliteCount) {
                if (status.usedInFix(i)) count++
            }
            satellitesUsedInFix = count
        }
    }

    private val locationListener = object : android.location.LocationListener {
        override fun onLocationChanged(location: Location) {
            if (location.accuracy > 25f) return
            if (location.provider == LocationManager.GPS_PROVIDER && satellitesUsedInFix < 4) return

            updateLocationPin(location.latitude, location.longitude, location.bearing)

            if (isTracking) {
                val latLng = LatLng(location.latitude, location.longitude)
                currentTrackPoints.add(latLng)
                updateActiveTrack()

                // Запоминаем время последней точки
                val prefs = requireContext().getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
                prefs.edit().putLong("last_track_point_time", System.currentTimeMillis()).apply()
            }
        }

        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}

        @Deprecated("Deprecated")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
    }

    private var pendingLat: Double? = null
    private var pendingLon: Double? = null
    private var pendingBearing: Float = 0f
    private var isFirstLocation = true
    private val currentTrackPoints = mutableListOf<LatLng>()
    private lateinit var trackPointDao: TrackPointDao
    private lateinit var streetDao: StreetDao
    private lateinit var streetSectionDao: StreetSectionDao
    private val apiService: ApiService = RetrofitClient.apiService
    private lateinit var prefs: SharedPreferences

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        MapLibre.getInstance(requireContext())
        return inflater.inflate(R.layout.fragment_main, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val db = AppDatabase.getDatabase(requireContext())
        trackPointDao = db.trackPointDao()
        streetDao = db.streetDao()
        streetSectionDao = db.streetSectionDao()

        mapView = view.findViewById(R.id.map)
        cityName = view.findViewById(R.id.city_name)
        coveragePercent = view.findViewById(R.id.coverage_percent)
        modeCard = view.findViewById(R.id.mode_card)
        modeInfoContainer = view.findViewById(R.id.mode_info_container)
        modeImage = view.findViewById(R.id.mode_image)
        modeTitle = view.findViewById(R.id.mode_title)
        modeDescription = view.findViewById(R.id.mode_description)
        startWalkBtn = view.findViewById(R.id.start_walk_btn)

        prefs = requireContext().getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        val mode = prefs.getString("tracking_mode", "background")

        if (mode == "manual") {
            isTracking = false
            modeCard.visibility = View.GONE
            startWalkBtn.visibility = View.VISIBLE
            startWalkBtn.text = "Начать прогулку"
        } else {
            isTracking = true
            modeCard.visibility = View.VISIBLE
            startWalkBtn.visibility = View.GONE

            modeImage.setImageResource(R.drawable.bg_mode_visual)
            modeTitle.text = "Исследуй город!"
            modeDescription.text = "Просто ходи по улицам, чтобы открыть новые места"

            viewLifecycleOwner.lifecycleScope.launch {
                delay(10_000)
                modeCard.visibility = View.GONE
            }

            TrackingService.start(requireContext())
        }

        startWalkBtn.setOnClickListener {
            isTracking = !isTracking
            startWalkBtn.text = if (isTracking) "Остановить прогулку" else "Начать прогулку"

            if (isTracking) {
                TrackingService.start(requireContext())
            } else {
                TrackingService.stop(requireContext())
                val today = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date())
                prefs.edit().putString("last_walk_date", today).apply()
                sendMapRequest()
            }
        }

        val locationManager = requireContext()
            .getSystemService(Context.LOCATION_SERVICE) as LocationManager

        locationManager.registerGnssStatusCallback(
            gnssCallback,
            Handler(Looper.getMainLooper())
        )

        mapView.onCreate(savedInstanceState)
        mapView.getMapAsync { mapLibreMap ->
            map = mapLibreMap
            mapLibreMap.setStyle(
                Style.Builder().fromUri("https://basemaps.cartocdn.com/gl/positron-gl-style/style.json")
            ) { style ->
                mapLibreMap.cameraPosition = CameraPosition.Builder()
                    .target(LatLng(0.0, 0.0))
                    .zoom(2.0)
                    .build()
                mapLibreMap.uiSettings.isLogoEnabled = false
                mapLibreMap.uiSettings.isAttributionEnabled = false
                mapLibreMap.uiSettings.setCompassGravity(Gravity.BOTTOM or Gravity.END)

                style.addImage(
                    "location-arrow",
                    ContextCompat.getDrawable(requireContext(), R.drawable.ic_location_arrow)!!
                )

                drawPassedSections(style)

                val emptySource = GeoJsonSource("active-track", FeatureCollection.fromFeatures(emptyList()))
                style.addSource(emptySource)

                val activeLayer = LineLayer("active-track-layer", "active-track")
                    .withProperties(
                        PropertyFactory.lineColor("#176b4b"),
                        PropertyFactory.lineWidth(4f)
                    )
                style.addLayer(activeLayer)

                pendingLat?.let { lat ->
                    pendingLon?.let { lon ->
                        drawLocationArrow(style, lat, lon, pendingBearing)
                        if (isFirstLocation) {
                            mapLibreMap.animateCamera(
                                CameraUpdateFactory.newCameraPosition(
                                    CameraPosition.Builder()
                                        .target(LatLng(lat, lon))
                                        .zoom(15.0)
                                        .build()
                                ),
                                1000
                            )
                            isFirstLocation = false
                        }
                    }
                }
            }
        }

        loadCityData(view)
        checkLocationPermission()
    }

    override fun onStart() { super.onStart(); mapView.onStart() }
    override fun onResume() {
        super.onResume()
        mapView.onResume()

        val prefs = requireContext().getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        val lastPointTime = prefs.getLong("last_track_point_time", 0L)
        if (lastPointTime > 0 && System.currentTimeMillis() - lastPointTime > 10 * 60 * 1000) {
            currentTrackPoints.clear()
            map?.getStyle { style ->
                val source = style.getSourceAs<GeoJsonSource>("active-track")
                source?.setGeoJson(FeatureCollection.fromFeatures(emptyList()))
            }
        }
    }
    override fun onPause() { super.onPause(); mapView.onPause() }
    override fun onStop() { super.onStop(); mapView.onStop() }

    override fun onDestroyView() {
        super.onDestroyView()
        val locationManager = requireContext()
            .getSystemService(Context.LOCATION_SERVICE) as LocationManager
        locationManager.unregisterGnssStatusCallback(gnssCallback)
        locationManager.removeUpdates(locationListener)
        mapView.onDestroy()
    }

    override fun onLowMemory() { super.onLowMemory(); mapView.onLowMemory() }
    override fun onSaveInstanceState(outState: Bundle) { super.onSaveInstanceState(outState); mapView.onSaveInstanceState(outState) }

    private fun loadCityData(view: View) {
        val db = AppDatabase.getDatabase(requireContext())
        val cityDao = db.cityDao()
        val historyDao = db.walksHistoryDao()

        viewLifecycleOwner.lifecycleScope.launch {
            val city = cityDao.getCity().first()
            if (city != null) {
                cityName.text = city.name
            }

            val totalSections = db.streetSectionDao().getTotalSections()
            val passed = db.streetSectionDao().getPassedIds().size
            val percent = if (totalSections > 0) (passed * 100.0 / totalSections) else 0.0
            coveragePercent.text = "Исследовано ${String.format("%.1f", percent)}%"
        }
    }

    private fun drawPassedSections(style: Style) {
        viewLifecycleOwner.lifecycleScope.launch {
            val passed = streetSectionDao.getPassedSections()
            val features = passed.mapNotNull { section ->
                try {
                    val lineString = LineString.fromJson(section.geometry)
                    Feature.fromGeometry(lineString)
                } catch (e: Exception) {
                    null
                }
            }

            val collection = FeatureCollection.fromFeatures(features)

            val existingSource = style.getSourceAs<GeoJsonSource>("passed-sections")
            if (existingSource != null) {
                existingSource.setGeoJson(collection)
            } else {
                val source = GeoJsonSource("passed-sections", collection)
                style.addSource(source)

                val layer = LineLayer("passed-sections-layer", "passed-sections")
                    .withProperties(
                        PropertyFactory.lineColor(ContextCompat.getColor(requireContext(), R.color.mint)),
                        PropertyFactory.lineWidth(4f)
                    )
                style.addLayer(layer)
            }
        }
    }

    private fun checkLocationPermission() {
        val fine = ContextCompat.checkSelfPermission(
            requireContext(), Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (fine || coarse) {
            checkGpsEnabled()
        } else {
            locationPermissionLauncher.launch(arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ))
        }
    }

    private fun checkGpsEnabled() {
        val locationManager = requireContext().getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val isGpsEnabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        val isNetworkEnabled = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)

        if (!isGpsEnabled && !isNetworkEnabled) {
            showGpsDisabledDialog()
        } else {
            requestLocation()
        }
    }

    private fun showGpsDisabledDialog() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Геолокация выключена")
            .setMessage("Для отслеживания прогулок включите геолокацию в настройках устройства")
            .setPositiveButton("Включить") { _, _ ->
                startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun showPermissionDeniedSnackbar() {
        view?.showSnackbar("Без доступа к геолокации трекинг невозможен")
    }

    private fun drawLocationArrow(style: Style, lat: Double, lon: Double, bearing: Float) {
        val point = Point.fromLngLat(lon, lat)
        val feature = Feature.fromGeometry(point)

        style.removeLayer("location-arrow-layer")
        style.removeSource("location-arrow-source")

        val source = GeoJsonSource("location-arrow-source", FeatureCollection.fromFeatures(listOf(feature)))
        style.addSource(source)

        val layer = org.maplibre.android.style.layers.SymbolLayer("location-arrow-layer", "location-arrow-source")
            .withProperties(
                PropertyFactory.iconImage("location-arrow"),
                PropertyFactory.iconRotate(bearing),
                PropertyFactory.iconRotationAlignment("map"),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true),
                PropertyFactory.iconSize(1.2f)
            )

        style.addLayer(layer)
    }

    private fun updateLocationPin(lat: Double, lon: Double, bearing: Float) {
        pendingLat = lat
        pendingLon = lon
        pendingBearing = bearing

        map?.let { mapLibreMap ->
            if (isFirstLocation) {
                mapLibreMap.animateCamera(
                    CameraUpdateFactory.newCameraPosition(
                        CameraPosition.Builder()
                            .target(LatLng(lat, lon))
                            .zoom(15.0)
                            .build()
                    ),
                    1000
                )
                isFirstLocation = false
            }

            mapLibreMap.getStyle { style ->
                drawLocationArrow(style, lat, lon, bearing)
            }
        }
    }

    private fun requestLocation() {
        val locationManager = requireContext()
            .getSystemService(Context.LOCATION_SERVICE) as LocationManager

        if (ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) return

        val provider = when {
            locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ->
                LocationManager.GPS_PROVIDER
            locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ->
                LocationManager.NETWORK_PROVIDER
            else -> return
        }

        locationManager.getLastKnownLocation(provider)?.let {
            updateLocationPin(it.latitude, it.longitude, it.bearing)
        }

        locationManager.requestLocationUpdates(
            provider,
            2000L,
            1f,
            locationListener,
            Looper.getMainLooper()
        )
    }

    private fun updateActiveTrack() {
        if (currentTrackPoints.size < 2) return

        map?.getStyle { style ->
            val source = style.getSourceAs<GeoJsonSource>("active-track")
            val points = currentTrackPoints.map { Point.fromLngLat(it.longitude, it.latitude) }
            val line = LineString.fromLngLats(points)
            source?.setGeoJson(FeatureCollection.fromFeature(Feature.fromGeometry(line)))
        }
    }

    private fun parseCityMapGzip(gzipBytes: ByteArray): List<StreetSectionDto> {
        val gzipStream = GZIPInputStream(gzipBytes.inputStream())
        val json = gzipStream.bufferedReader().use { it.readText() }
        val array = Gson().fromJson(json, Array<StreetSectionDto>::class.java)
        return array.toList()
    }

    private fun sendMapRequest() {
        viewLifecycleOwner.lifecycleScope.launch {
            val db = AppDatabase.getDatabase(requireContext())
            try {
                val unsent = trackPointDao.getUnsentPoints().first()
                val cityId = db.cityDao().getCity().first()?.id ?: 0L
                val userId = db.userDao().getUser().first()?.id?.toInt() ?: 1

                Log.d("MapLoad", "sendMapRequest: unsent=${unsent.size}, cityId=$cityId, userId=$userId")

                val request = MapRequestDto(
                    userId = userId,
                    cityId = cityId,
                    coordinates = unsent.map { CoordinateDto(it.latitude, it.longitude) },
                    matchedSectionIds = streetSectionDao.getPassedIds()
                )

                Log.d("MapLoad", "Отправляю sync: coords=${request.coordinates.size}, matched=${request.matchedSectionIds.size}")

                val response = apiService.syncMap(request)

                Log.d("MapLoad", "sync ответ: city=${response.city}, mapUrl=${response.mapUrl}, walked=${response.walkedSectionIds?.size}")

                trackPointDao.markAllSent()
                trackPointDao.deleteSentPoints()

                //город новый, то сохраняем и скачиваем карту
                response.city?.let { city ->
                    Log.d("MapLoad", "Город новый: ${city.name} (id=${city.id})")
                    saveCityAndMap(city)
                }

                //список секций не совпал
                response.walkedSectionIds?.let { ids ->
                    Log.d("MapLoad", "walkedSectionIds: ${ids.size}")
                    streetSectionDao.clearPrePassed()
                    streetSectionDao.markPassed(ids)

                    val historyDao = db.walksHistoryDao()
                    val now = System.currentTimeMillis()
                    val historyEntries = ids.map { WalksHistory(idSection = it, passedDate = now) }
                    historyDao.insertAll(historyEntries)
                }

                map?.getStyle { style -> drawPassedSections(style) }
            } catch (e: Exception) {
                Log.e("Sync", "Ошибка sync: ${e.message}", e)
                view?.showSnackbar("Ошибка синхронизации: ${e.message}")
            }
        }
    }
    private suspend fun saveCityAndMap(city: CityDto) {
        val db = AppDatabase.getDatabase(requireContext())
        db.cityDao().saveCity(com.example.cityexplorer.database.City(city.id, city.name))

        Log.d("MapLoad", "saveCityAndMap вызван, скачиваю карту")
        //закачка карты
        val body = apiService.downloadMap(city.id)
        val sections = parseCityMapGzip(body.bytes())
        Log.d("MapLoad", "Секций получено: ${sections.size}")

        //сохранение улиц
        val streets = sections.map { it.streetId }.distinct().map {
            Street(id = it, cityId = city.id, name = "")
        }
        streetDao.insertAll(streets)

        //сохранение секций
        val streetSections = sections.map { dto ->
            val geometry = """{"type":"LineString","coordinates":[[${dto.startLongitude},${dto.startLatitude}],[${dto.endLongitude},${dto.endLatitude}]]}"""
            StreetSection(
                id = dto.id,
                idStreet = dto.streetId,
                geometry = geometry,
                isPassed = dto.isWalked,
                isPrePassed = false
            )
        }
        streetSectionDao.insertAll(streetSections)
        Log.d("MapLoad", "Секции сохранены: ${streetSections.size}")

        val userId = db.userDao().getUser().first()?.id?.toInt() ?: 1
        val walked = apiService.getWalked(city.id, userId)
        if (walked.isNotEmpty()) {
            streetSectionDao.markPassed(walked)
            map?.getStyle { style -> drawPassedSections(style) }
        }
    }
}