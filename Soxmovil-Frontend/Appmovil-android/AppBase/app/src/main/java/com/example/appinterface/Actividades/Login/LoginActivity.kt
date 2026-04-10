package com.example.appinterface.Actividades.Login

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.appinterface.Actividades.Main.MainActivity
import com.example.appinterface.Api.RetrofitInstance
import com.example.appinterface.Modelos.Auth.LoginRequest
import com.example.appinterface.Modelos.Auth.LoginResponse
import com.example.appinterface.R
import com.example.appinterface.Utils.SessionManager
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class LoginActivity : AppCompatActivity() {

    private lateinit var session: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        session = SessionManager(this)

        if (session.haySession()) {
            irAlDashboard(session.getRol() ?: "")
            return
        }


        val btnLogin    = findViewById<Button>(R.id.btnLogin)
        val etEmail     = findViewById<EditText>(R.id.etEmail)
        val etPassword  = findViewById<EditText>(R.id.etPassword)
        val progressBar = findViewById<ProgressBar>(R.id.progressBar)
        val tvError     = findViewById<TextView>(R.id.tvError)

        btnLogin.setOnClickListener {
            val login    = etEmail.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (login.isEmpty() || password.isEmpty()) {
                tvError.text = "Completa todos los campos"
                tvError.visibility = View.VISIBLE
                return@setOnClickListener
            }

            progressBar.visibility = View.VISIBLE
            btnLogin.isEnabled = false
            tvError.visibility = View.GONE

            val request = LoginRequest(login = login, contrasena = password)

            RetrofitInstance.apiAuth.login(request).enqueue(object : Callback<LoginResponse> {

                override fun onResponse(call: Call<LoginResponse>, response: Response<LoginResponse>) {
                    progressBar.visibility = View.GONE
                    btnLogin.isEnabled = true

                    if (response.isSuccessful) {
                        val body = response.body()!!

                        session.guardarSesion(
                            token   = body.token,
                            rol     = body.rol,
                            nombres = body.nombres,
                            email   = body.email
                        )
                        RetrofitInstance.token = body.token

                        irAlDashboard(body.rol)

                    } else {
                        tvError.text = when (response.code()) {
                            401  -> "Credenciales incorrectas"
                            403  -> "Sin permisos"
                            else -> "Error ${response.code()}"
                        }
                        tvError.visibility = View.VISIBLE
                    }
                }

                override fun onFailure(call: Call<LoginResponse>, t: Throwable) {
                    progressBar.visibility = View.GONE
                    btnLogin.isEnabled = true
                    tvError.text = "Sin conexión al servidor"
                    tvError.visibility = View.VISIBLE
                }
            })
        }
    }

    private fun irAlDashboard(rol: String) {
        val destino = when (rol) {
            "Administrador" -> Class.forName("com.example.appinterface.Actividades.Dashboard.DashboardAdminActivity")
            "Bodeguero"     -> Class.forName("com.example.appinterface.Actividades.Dashboard.DashboardBodegueroActivity")
            "Conductor"     -> Class.forName("com.example.appinterface.Actividades.Dashboard.DashboardConductorActivity")
            "Cliente"       -> Class.forName("com.example.appinterface.Actividades.Dashboard.DashboardClienteActivity")
            else            -> MainActivity::class.java
        }
        startActivity(Intent(this, destino))
        finish()
    }
}