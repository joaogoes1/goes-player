package com.goesplayer.presentation

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.goesplayer.library.impl.data.LibrarySync
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    val viewModel by viewModels<MainActivityViewModel>()

    @Inject
    lateinit var librarySync: LibrarySync

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        librarySync.start()
        setContent {
            GoesPlayerApp(viewModel)
        }
    }
}
