package ca.georgebrown3074.p66.personalrestaurantguide.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import ca.georgebrown3074.p66.personalrestaurantguide.R
import ca.georgebrown3074.p66.personalrestaurantguide.data.Restaurant
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/**
 * Directions, calling and sharing used by the details screen and the full-screen map.
 * Google Maps uses the device's current location as the start of the route.
 */
object RestaurantIntents {

    private const val FACEBOOK_PACKAGE = "com.facebook.katana"
    private const val TWITTER_PACKAGE = "com.twitter.android"

    /** Lets the user pick email, Facebook, X (Twitter) or any other app to share with. */
    fun showShareOptions(context: Context, restaurant: Restaurant) {
        val options = arrayOf(
            context.getString(R.string.share_email),
            context.getString(R.string.share_facebook),
            context.getString(R.string.share_twitter),
            context.getString(R.string.share_other)
        )
        MaterialAlertDialogBuilder(context)
            .setTitle(context.getString(R.string.share_title, restaurant.name))
            .setItems(options) { _, which ->
                when (which) {
                    0 -> shareByEmail(context, restaurant)
                    1 -> shareToFacebook(context, restaurant)
                    2 -> shareToTwitter(context, restaurant)
                    else -> shareWithOtherApps(context, restaurant)
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    /** Opens the dialer with the number filled in. No call permission is needed. */
    fun dialPhone(context: Context, phone: String) {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phone)}"))
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, R.string.no_phone_app, Toast.LENGTH_SHORT).show()
        }
    }

    fun openDirections(context: Context, restaurant: Restaurant) {
        val uri = Uri.parse(
            "https://www.google.com/maps/dir/?api=1&destination=${destinationQuery(restaurant)}"
        )
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, R.string.no_maps_app, Toast.LENGTH_SHORT).show()
        }
    }

    fun shareByEmail(context: Context, restaurant: Restaurant) {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:")
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.share_subject, restaurant.name))
            putExtra(Intent.EXTRA_TEXT, shareBody(context, restaurant))
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, R.string.no_email_app, Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * The Facebook app only accepts a link (it ignores any text), so the map link is shared.
     * Without the app, Facebook's web share page opens in the browser instead.
     */
    fun shareToFacebook(context: Context, restaurant: Restaurant) {
        val link = mapLink(restaurant)
        val appIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            setPackage(FACEBOOK_PACKAGE)
            putExtra(Intent.EXTRA_TEXT, link)
        }
        val webUri = Uri.parse("https://www.facebook.com/sharer/sharer.php?u=${Uri.encode(link)}")
        startAppOrWeb(context, appIntent, webUri)
    }

    /** Posts a short message with the map link, in the X app if installed, otherwise on the web. */
    fun shareToTwitter(context: Context, restaurant: Restaurant) {
        val text = shortShareText(context, restaurant)
        val link = mapLink(restaurant)
        val appIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            setPackage(TWITTER_PACKAGE)
            putExtra(Intent.EXTRA_TEXT, "$text $link")
        }
        val webUri = Uri.parse(
            "https://twitter.com/intent/tweet?text=${Uri.encode(text)}&url=${Uri.encode(link)}"
        )
        startAppOrWeb(context, appIntent, webUri)
    }

    /** The system share sheet, for messaging apps, notes and anything else installed. */
    fun shareWithOtherApps(context: Context, restaurant: Restaurant) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.share_subject, restaurant.name))
            putExtra(Intent.EXTRA_TEXT, shareBody(context, restaurant))
        }
        try {
            context.startActivity(Intent.createChooser(send, context.getString(R.string.share)))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, R.string.no_share_app, Toast.LENGTH_SHORT).show()
        }
    }

    private fun startAppOrWeb(context: Context, appIntent: Intent, webUri: Uri) {
        try {
            context.startActivity(appIntent)
            return
        } catch (_: ActivityNotFoundException) {
            // The app is not installed, so use the website.
        }
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, R.string.no_browser_app, Toast.LENGTH_SHORT).show()
        }
    }

    private fun shortShareText(context: Context, restaurant: Restaurant): String {
        return if (restaurant.rating > 0f) {
            context.getString(
                R.string.share_short_rated,
                restaurant.name,
                restaurant.rating.toInt()
            )
        } else {
            context.getString(R.string.share_short, restaurant.name)
        }
    }

    private fun mapLink(restaurant: Restaurant): String =
        "https://www.google.com/maps/search/?api=1&query=${destinationQuery(restaurant)}"

    private fun destinationQuery(restaurant: Restaurant): String {
        val latitude = restaurant.latitude
        val longitude = restaurant.longitude
        return if (latitude != null && longitude != null) {
            "$latitude,$longitude"
        } else {
            Uri.encode(restaurant.address.ifBlank { restaurant.name })
        }
    }

    private fun shareBody(context: Context, restaurant: Restaurant): String {
        val phones = if (restaurant.phones.isEmpty()) {
            context.getString(R.string.no_phone)
        } else {
            restaurant.phones.joinToString(", ")
        }
        val tags = if (restaurant.tags.isEmpty()) {
            context.getString(R.string.no_tags)
        } else {
            restaurant.tags.joinToString(", ")
        }
        val rating = if (restaurant.rating <= 0f) {
            context.getString(R.string.not_rated)
        } else {
            context.getString(R.string.rating_value, restaurant.rating.toInt())
        }
        val description = restaurant.description.ifBlank {
            context.getString(R.string.no_description)
        }
        return context.getString(
            R.string.share_body,
            restaurant.name,
            restaurant.address,
            phones,
            rating,
            tags,
            description,
            mapLink(restaurant)
        )
    }
}
