package cm.naxa.services.beneficiary

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.pm.PackageManager
import android.os.Bundle
import android.text.InputType
import android.widget.*
import java.util.concurrent.Executors

class MainActivity:Activity() {
    private val executor=Executors.newSingleThreadExecutor()
    private lateinit var column:LinearLayout
    private lateinit var status:TextView
    private val registrations by lazy { enrollments(applicationContext) }
    private val panels = mutableListOf<() -> Unit>()
    private lateinit var reviewRows: LinearLayout
    private var busy = false
    private var permissionPending: CreditEnrollment? = null
    private val reasons=arrayOf("wrong_amount","wrong_payer","wrong_destination","ambiguous_reference","outside_window","other")
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        column=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(24,32,24,24)}
        setContentView(ScrollView(this).apply{addView(column)})
        label("NAXA SERVICES — bénéficiaire central")
        label("Application administrative privée. Aucun PIN, OTP ou SMS du payeur. Une réception seule ne valide aucun abonnement.")
        val login=field("Identifiant du compte central")
        val password=field("Mot de passe").apply{inputType=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD}
        lateinit var device: EditText
        status = TextView(this)
        button("Connexion du compte central") {
            if (busy) return@button
            val id = login.text.toString().trim()
            val secret = password.text.toString()
            password.text.clear()
            device.text.clear()
            permissionPending = null
            ++reviewEpoch
            reviewRows.removeAllViews()
            status.text = "Connexion en cours."
            work {
                BeneficiaryApi.login(this, id, secret)
                val ref = BeneficiaryApi.sessionReference(this)
                runOnUiThread { status.text = "Session à enrôler hors application : $ref" }
            }
        }
        label("Pour deux lignes, vérifiez chaque identifiant séparément. Le serveur indique l’opérateur.")
        device = field("Identifiant UUID fourni pour cet opérateur")
        button("Vérifier et ajouter cet opérateur") {
            if (busy) return@button
            val id = device.text.toString().trim()
            ++reviewEpoch
            reviewRows.removeAllViews()
            status.text = "Vérification en cours."
            work {
                val channel = BeneficiaryApi.verify(this, id)
                registrations.enroll(channel, id)
                runOnUiThread {
                    device.text.clear()
                    status.text = operator(channel) + " vérifié. Autorisez la réception pour cette ligne."
                }
            }
        }
        column.addView(status)
        for (channel in CreditEnrollments.channels) addOperator(channel)
        button("Actualiser les états de capture") { refresh() }
        reviewRows = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        column.addView(reviewRows)
        button("Désactiver les deux lignes et déconnecter") {
            if (busy) return@button
            permissionPending = null
            BeneficiaryApi.clear(this)
            device.text.clear()
            ++reviewEpoch
            reviewRows.removeAllViews()
            refresh()
            status.text = "Session effacée et réception désactivée."
        }
        refresh()
    }

    private fun operator(channel: String) = if (channel == "mtn_momo") "MTN MoMo" else "Orange Money"
    private fun permitted() = checkSelfPermission(Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
    private fun refresh() = panels.forEach { it() }

    override fun onResume() {
        super.onResume()
        if (!permitted()) registrations.disableAll()
        refresh()
    }

    private fun addOperator(channel: String) {
        val name = operator(channel)
        label(name)
        val info = TextView(this)
        column.addView(info)
        val consent = CheckBox(this).apply {
            text = "J’autorise la réception des seuls SMS de crédit $name."
            isSaveEnabled = false
        }
        column.addView(consent)
        val review = Button(this).apply {
            text = "Anomalies $name"
            setOnClickListener { loadReview(channel) }
        }
        column.addView(review)
        panels.add {
            val entry = registrations.get(channel)
            consent.isEnabled = entry != null && !busy
            consent.isChecked = entry?.enabled == true && permitted()
            review.isEnabled = entry != null && !busy
            info.text = if (entry == null) "À enrôler" else {
                val count = CaptureIncidents.outstanding(this, entry.device)
                val last = registrations.lastStatus(channel) ?: "Aucune capture signalée."
                val warning = if (count > 0) " Vérifier avant tout nouveau paiement." else ""
                "$last\nSans accusé serveur : $count.$warning"
            }
        }
        consent.setOnClickListener {
            val entry = registrations.get(channel)
            if (entry == null || busy) {
                refresh()
            } else if (consent.isChecked && !permitted()) {
                consent.isChecked = false
                registrations.disableAll()
                permissionPending = registrations.get(channel)
                requestPermissions(arrayOf(Manifest.permission.RECEIVE_SMS), 100)
            } else {
                updateConsent(entry, consent.isChecked)
            }
        }
    }

    private fun updateConsent(entry: CreditEnrollment, enabled: Boolean) {
        try {
            if (registrations.get(entry.channel) == entry) {
                registrations.consent(entry.channel, entry.device, enabled)
            }
        } catch (_: Exception) {
            status.text = "Enregistrement impossible. Vérifiez l’autorisation SMS dans Android."
        }
        refresh()
    }

    private fun field(hintText:String)=EditText(this).apply{hint=hintText;setSingleLine(true);column.addView(this)}
    private fun label(value:String){column.addView(TextView(this).apply{text=value;textSize=16f})}
    private fun button(value:String,action:()->Unit){column.addView(Button(this).apply{text=value;setOnClickListener{action()}})}
    private fun work(action:()->Unit){
        if(busy)return
        busy=true
        refresh()
        executor.execute{
            try{action()}catch(_:Exception){runOnUiThread{status.text="Opération non confirmée. Vérifier l’enrôlement, le réseau et le service central."}}
            finally{runOnUiThread{busy=false;refresh()}}
        }
    }
    private var reviewEpoch=0L
    private fun scope(channel: String):ReviewScope?=ReviewScope(
        SecureVault.get(this,"supabase_user_id").orEmpty(), registrations.get(channel)?.device.orEmpty(),
        channel).takeIf{it.valid(it)}
    private fun loadReview(channel: String){
        if(busy)return
        val owner=scope(channel) ?: return
        val id=owner.device
        val version=++reviewEpoch
        reviewRows.removeAllViews()
        status.text="Actualisation de la revue."
        work {
            val rows=BeneficiaryApi.review(this,id)
            runOnUiThread {
                reviewRows.removeAllViews()
                if(isDestroyed || isFinishing || !owner.valid(scope(channel)) || version!=reviewEpoch)return@runOnUiThread
                status.text=operator(channel)+" · Candidats : "+rows.length()
                for(i in 0 until rows.length()){
                    val row=rows.optJSONObject(i)?:continue
                    reviewRows.addView(TextView(this).apply{text=row.optString("status")+" · "+row.optLong("amount_xaf")+" FCFA · "+row.optString("transaction_reference")+" · payeur …"+row.optString("payer_tail")})
                    if(row.optString("status")=="review"){
                        reviewRows.addView(Button(this).apply{text="Rejeter avec motif";setOnClickListener{
                            AlertDialog.Builder(this@MainActivity).setTitle("Motif du rejet").setItems(reasons){_,index->
                                AlertDialog.Builder(this@MainActivity).setMessage("Confirmer le rejet de ce candidat ? Aucun droit ne sera activé.")
                                    .setNegativeButton("Annuler",null).setPositiveButton("Confirmer"){_,_->
                                        if(!owner.mayReject(scope(channel),row.optString("status"),row.optString("id"),version,reviewEpoch)) {
                                            reviewRows.removeAllViews();status.text="Enrôlement modifié. Actualisez la file."
                                        } else if(!busy) {
                                            ++reviewEpoch
                                            reviewRows.removeAllViews()
                                            work {
                                                check(owner.valid(scope(channel)))
                                                BeneficiaryApi.reject(this@MainActivity,id,row.getString("id"),reasons[index]) { owner.valid(scope(channel)) }
                                                runOnUiThread {
                                                    if(!isDestroyed && owner.valid(scope(channel))) status.text="Rejet confirmé. Actualisez la file."
                                                }
                                            }
                                        }
                                    }.show()
                            }.show()
                        }})
                    }
                }
            }
        }
    }
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != 100) return
        val target = permissionPending ?: return
        permissionPending = null
        val granted = permissions.firstOrNull() == Manifest.permission.RECEIVE_SMS &&
            grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED && permitted()
        updateConsent(target, granted)
    }
}
