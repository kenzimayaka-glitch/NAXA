package cm.naxa.naxa360

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat

// Standalone surface. Supply a new epoch when the host revokes or replaces
// the active grant. The private export callback runs on the I/O dispatcher.
@Composable internal fun FieldFormScreen(
    store: FieldFormStore, actor: String, visible: Boolean, epoch: Long,
    onClose: () -> Unit, privateExport: (FieldTicket) -> Unit
) {
    if (!visible) return
    val locale = LocalConfiguration.current.locales[0]
    fun t(fr: String, en: String, ar: String) = when (locale.language) {
        "en" -> en
        "ar" -> ar
        else -> fr
    }
    key(store, actor, epoch) {
        val scope = rememberCoroutineScope()
        var page by remember { mutableStateOf<FieldPage?>(null) }
        var rows by remember { mutableStateOf(listOf<FieldInput>()) }
        var busy by remember { mutableStateOf(true) }
        var failed by remember { mutableStateOf(false) }
        var status by remember { mutableStateOf("") }
        var discard by remember { mutableStateOf(false) }
        val current = page
        val dirty = current != null && current.editing && rows != current.rows
        fun close() {
            if (!busy) {
                if (dirty) discard = true else onClose()
            }
        }
        BackHandler { close() }
        suspend fun applyChange(message: String, action: () -> FieldPage) {
            try {
                val result = withContext(Dispatchers.IO) { action() }
                page = result
                rows = result.rows
                status = message
                failed = false
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                failed = true
                status = ""
            } finally { busy = false }
        }
        fun change(message: String, action: () -> FieldPage) {
            if (busy) return
            busy = true
            scope.launch { applyChange(message, action) }
        }
        LaunchedEffect(Unit) { applyChange("") { store.open(actor) } }

        if (discard) AlertDialog(onDismissRequest = { discard = false },
            title = { Text(t("Abandonner les modifications ?", "Discard changes?", "تجاهل التعديلات؟")) },
            confirmButton = {
                TextButton(onClick = onClose, modifier = Modifier.testTag("field-discard")) {
                    Text(t("Abandonner", "Discard", "تجاهل"))
                }
            },
            dismissButton = {
                TextButton({ discard = false }) { Text(t("Continuer", "Keep editing", "متابعة التعديل")) }
            })
        Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            TextButton(onClick = { close() }, enabled = !busy, modifier = Modifier.testTag("field-close")) {
                Text(t("Retour", "Back", "رجوع"))
            }
            Text(t("Relevé terrain", "Field record", "سجل ميداني"), Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineSmall)
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (failed) Text(t("Vérifiez les lignes et vos droits, puis rouvrez le relevé.",
                "Check the entries and your access, then reopen the record.",
                "تحقق من البيانات والصلاحيات ثم أعد فتح السجل."),
                Modifier.testTag("field-error"), color = MaterialTheme.colorScheme.error)
            if (current == null) return@Column
            val revision = current.submitted + if (current.editing) 1 else 0
            if (!store.can(actor, revision, FieldAction.READ)) return@Column
            val editable = current.editing && store.can(actor, revision, FieldAction.EDIT)
            val label = when {
                current.approved -> t("Approuvé", "Approved", "معتمد")
                current.editing -> t("Brouillon", "Draft", "مسودة")
                else -> t("À examiner", "Awaiting review", "قيد المراجعة")
            }
            Text(label + " · v" + revision, Modifier.testTag("field-state"))
            if (status.isNotEmpty()) Text(status, Modifier.testTag("field-status"))
            FieldDocuments(store,actor,current,revision,editable,!busy && !dirty,
                { message,operation -> change(message,operation) },{ failed=true })
            val money = NumberFormat.getIntegerInstance(locale)
            fun replace(index: Int, row: FieldInput) {
                rows = rows.toMutableList().also { it[index] = row }
                status = ""
                failed = false
            }
            for ((index, row) in rows.withIndex()) {
                HorizontalDivider()
                Text(t("Ligne ", "Line ", "السطر ") + (index + 1), style = MaterialTheme.typography.titleMedium)
                if (editable) {
                    OutlinedTextField(row.product, {
                        if (it.length <= 64 && it.none { c -> c.isISOControl() }) replace(index, row.copy(product = it))
                    }, label = { Text(t("Code produit", "Product code", "رمز المنتج")) },
                        modifier = Modifier.fillMaxWidth().testTag("field-product-" + index),
                        singleLine = true, enabled = !busy)
                    OutlinedTextField(row.quantity, {
                        if (it.length <= 10 && it.all { c -> c.isDigit() })
                            replace(index, row.copy(quantity = it.map { c -> c.digitToInt() }.joinToString("")))
                    }, label = { Text(t("Quantité", "Quantity", "الكمية")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("field-qty-" + index),
                        singleLine = true, enabled = !busy)
                    OutlinedTextField(row.minor, {
                        if (it.length <= 19 && it.all { c -> c.isDigit() })
                            replace(index, row.copy(minor = it.map { c -> c.digitToInt() }.joinToString("")))
                    }, label = { Text(t("Prix en unités mineures", "Unit price in minor units", "السعر بالوحدة الصغرى")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("field-price-" + index),
                        singleLine = true, enabled = !busy)
                    if (rows.size > 1) TextButton({
                        rows = rows.filterIndexed { i, _ -> i != index }
                        status = ""
                    }, Modifier.testTag("field-remove-" + index), enabled = !busy) {
                        Text(t("Retirer la ligne ", "Remove line ", "حذف السطر ") + (index + 1))
                    }
                } else {
                    Text(row.product + " · " + row.quantity + " × " + row.minor, Modifier.testTag("field-row-" + index))
                }
                val subtotal = runCatching { row.item().subtotal }.getOrNull()
                if (subtotal != null) Text(t("Sous-total", "Subtotal", "المجموع الفرعي") + " · " + money.format(subtotal))
            }
            val total = runCatching { rows.fold(0L) { sum, row -> Math.addExact(sum, row.item().subtotal) } }.getOrNull()
            Text(t("Total en unités mineures", "Total in minor units", "الإجمالي بالوحدة الصغرى") +
                " · " + (total?.let { money.format(it) } ?: "—"), Modifier.testTag("field-total"),
                style = MaterialTheme.typography.titleLarge)
            val generation = current.generation
            if (editable) {
                OutlinedButton({ rows = rows + FieldInput(); status = "" }, Modifier.testTag("field-add"),
                    enabled = !busy && rows.size < 100) { Text(t("Ajouter une ligne", "Add line", "إضافة سطر")) }
                OutlinedButton({
                    val values = rows
                    change(t("Brouillon enregistré", "Draft saved", "تم حفظ المسودة")) {
                        store.save(actor, generation, values, false)
                    }
                }, Modifier.testTag("field-save"), enabled = !busy) { Text(t("Enregistrer", "Save", "حفظ")) }
                Button({
                    val values = rows
                    change("") { store.save(actor, generation, values, true) }
                }, Modifier.testTag("field-submit"), enabled = !busy && total != null && (!current.photoRequired || current.proof!=null)) {
                    Text(t("Soumettre", "Submit", "إرسال"))
                }
            } else if (!current.approved && !current.editing) {
                if (store.can(actor, revision, FieldAction.EDIT)) OutlinedButton({
                    change("") { store.revise(actor, generation) }
                }, Modifier.testTag("field-revise"), enabled = !busy) { Text(t("Corriger", "Revise", "تصحيح")) }
                if (store.can(actor, revision, FieldAction.APPROVE)) Button({
                    change("") { store.approve(actor, generation) }
                }, Modifier.testTag("field-approve"), enabled = !busy) { Text(t("Approuver", "Approve", "اعتماد")) }
            } else if (current.approved && store.can(actor, revision, FieldAction.EXPORT)) {
                Button({
                    change(t("Export privé terminé", "Private export completed", "اكتمل التصدير الخاص")) {
                        store.export(actor, generation, privateExport)
                        current
                    }
                }, Modifier.testTag("field-export"), enabled = !busy) {
                    Text(t("Exporter en TSV", "Export TSV", "تصدير TSV"))
                }
            }
        }
    }
}

@Composable private fun FieldDocuments(store:FieldFormStore,actor:String,page:FieldPage,revision:Int,
    editable:Boolean,canChange:Boolean,change:(String,()->FieldPage)->Unit,fail:()->Unit) {
    val proof=page.proof
    val generation=page.generation
    if(proof!=null) {
        val label=journeyText("Photo justificative","Supporting photo","صورة الإثبات")
        var image by remember(proof,generation) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
        var unavailable by remember(proof,generation) { mutableStateOf(false) }
        LaunchedEffect(proof,generation) {
            try {
                val decoded=withContext(Dispatchers.IO) {
                    val bytes=store.proof(actor,generation)
                    requireNotNull(BitmapFactory.decodeByteArray(bytes,0,bytes.size)).asImageBitmap()
                }
                if(store.can(actor,revision,FieldAction.READ))image=decoded
            } catch(e:CancellationException) { throw e }
            catch(_:Exception) { unavailable=true }
        }
        image?.let {
            Image(it,label,Modifier.fillMaxWidth().heightIn(max=360.dp).testTag("field-photo-preview"))
        }
        if(unavailable)Text(journeyText("Photo indisponible","Photo unavailable","الصورة غير متاحة"))
        Text(label+" · v"+revision+" · "+proof.digest.take(12),Modifier.testTag("field-photo-proof"))
    }
    if(!editable)return
    if(page.photoRequired && proof==null)Text(journeyText("Photo obligatoire pour ce modèle",
        "This template requires a photo","الصورة مطلوبة لهذا النموذج"),Modifier.testTag("field-photo-required"))
    Text(journeyText("Enregistrez les lignes avant la sélection. Au retour, rouvrez la collecte si nécessaire.",
        "Save your rows before choosing a file. Reopen the field form on return if needed.",
        "احفظ السطور قبل اختيار ملف. أعد فتح الاستمارة عند العودة إذا لزم الأمر."))
    val registry=LocalActivityResultRegistryOwner.current?.activityResultRegistry ?: return
    val resolver=LocalContext.current.contentResolver
    val done=journeyText("Pièce enregistrée localement","Saved on this device","تم الحفظ على الجهاز")
    val ready by rememberUpdatedState(canChange)
    val commitSelection by rememberUpdatedState(change)
    val onError by rememberUpdatedState(fail)
    val identity=remember(store,actor,generation) {
        bookHash(listOf(store.scope,store.record,actor,revision,generation).joinToString("|").toByteArray())
    }
    // The host deliberately unmounts on STOP. Register again for the exact
    // encrypted draft after the user re-enters under a freshly validated mandate.
    @Composable fun picker(model:Boolean,title:String,tag:String) {
        var launcher by remember(identity,model) { mutableStateOf<ActivityResultLauncher<Array<String>>?>(null) }
        DisposableEffect(identity,model,registry) {
            val handle=registry.register("field.$identity.$model",ActivityResultContracts.OpenDocument()) { uri:Uri? ->
                if(uri!=null) {
                    if(!ready || !store.can(actor,revision,FieldAction.EDIT))onError()
                    else commitSelection(done) {
                        check(store.can(actor,revision,FieldAction.EDIT))
                        val bytes=FieldAttachment.document(resolver,uri,model)
                        if(model)store.requirePhotoModel(actor,generation,bytes)
                        else store.attach(actor,generation,bytes)
                    }
                }
            }
            launcher=handle
            onDispose { handle.unregister() }
        }
        OutlinedButton({
            val types=if(model)arrayOf("application/json","application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                else arrayOf("image/jpeg","image/png")
            try {
                check(store.can(actor,revision,FieldAction.EDIT))
                checkNotNull(launcher).launch(types)
            } catch(_:Exception) { onError() }
        },Modifier.testTag(tag),enabled=canChange && launcher!=null) { Text(title) }
    }
    picker(false,journeyText("Choisir une photo · 4 Mio max.","Choose photo · 4 MiB max.","اختيار صورة · ٤ ميبيبايت كحد أقصى"),
        "field-photo-pick")
    if(proof!=null) {
        val removed=journeyText("Photo du brouillon retirée","Draft photo removed","تم حذف صورة المسودة")
        TextButton({ change(removed) { store.attach(actor,generation,null) } },
            Modifier.testTag("field-photo-remove"),enabled=canChange) {
            Text(journeyText("Retirer la photo","Remove photo","حذف الصورة"))
        }
    }
    if(!page.photoRequired)picker(true,journeyText("Modèle avec photo obligatoire · XLSX / Kobo",
        "Photo-required template · XLSX / Kobo","نموذج يتطلب صورة · XLSX / Kobo"),"field-template-pick")
}
