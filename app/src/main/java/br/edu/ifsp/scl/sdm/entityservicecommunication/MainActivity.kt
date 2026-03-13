package br.edu.ifsp.scl.sdm.entityservicecommunication

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ServiceConnection
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import br.edu.ifsp.scl.sdm.entityservicecommunication.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    private val amb: ActivityMainBinding by lazy {
        ActivityMainBinding.inflate(layoutInflater)
    }
    private lateinit var incrementServiceIntent: Intent
    private var counter = 0
    private var incrementBoundServiceInterface: IncrementBoundServiceInterface? = null

    private val incrementServiceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            incrementBoundServiceInterface = IncrementBoundServiceInterface.Stub.asInterface(service)
        }
        override fun onServiceDisconnected(name: ComponentName?) {
            incrementBoundServiceInterface = null
        }
    }

    private val incrementBroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(p0: Context?, p1: Intent?) {
            p1?.getIntExtra("VALUE", -1)?.also { value ->
                counter = value
                Toast.makeText(this@MainActivity, "You clicked $counter times.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(amb.root)
        incrementServiceIntent = Intent(this, IncrementService::class.java)
        with(amb) {
            mainTb.apply {
                getString(R.string.app_name).also { setTitle(it) }
                setSupportActionBar(this)
            }
            incrementBt.setOnClickListener {
                incrementBoundServiceInterface?.also { boundService ->
                    counter = boundService.increment(counter)
                    Toast.makeText(this@MainActivity, "You clicked $counter times.", Toast.LENGTH_SHORT).show()
                } ?: startService(incrementServiceIntent.apply {
                    putExtra("VALUE", counter)
                })
            }
        }
    }

    override fun onStart() {
        super.onStart()
        registerReceiver(
            incrementBroadcastReceiver,
            IntentFilter("INCREMENT_VALUE_ACTION"),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                RECEIVER_NOT_EXPORTED
            } else {
                Context.RECEIVER_VISIBLE_TO_INSTANT_APPS
            }
        )
        bindService(
            Intent(this, IncrementBoundService::class.java),
            incrementServiceConnection,
            Context.BIND_AUTO_CREATE
        )
    }

    override fun onStop() {
        super.onStop()
        unregisterReceiver(incrementBroadcastReceiver)
        unbindService(incrementServiceConnection)
    }

    override fun onDestroy() {
        super.onDestroy()
        stopService(incrementServiceIntent)
    }
}