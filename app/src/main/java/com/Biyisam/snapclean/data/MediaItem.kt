package com.Biyisam.snapclean.data

import android.net.Uri

data class MediaItem(
    val id: Long,
    val uri: Uri,
    val name: String,
    val sizeBytes: Long,
    val bucketName: String,
    val isVideo: Boolean,
    val dHash: Long = 0L,
    val dateAdded: Long = 0L
)
