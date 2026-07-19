package com.example.neuralbitev3.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore


fun loadBitmap(
    context: Context,
    uri: Uri
): Bitmap {

    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {

        val source =
            ImageDecoder.createSource(
                context.contentResolver,
                uri
            )

        ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }

    } else {

        MediaStore.Images.Media.getBitmap(
            context.contentResolver,
            uri
        )

    }

}