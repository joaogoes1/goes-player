package com.goesplayer.presentation

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import com.goesplayer.library.impl.data.LibrarySync
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var librarySync: LibrarySync

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        librarySync.start()
        setContent {
            GoesPlayerApp(onPermissionGranted = librarySync::requestSync)
        }
    }
}
