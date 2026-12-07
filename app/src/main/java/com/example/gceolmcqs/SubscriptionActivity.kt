package com.example.gceolmcqs

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.Html
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doOnTextChanged
import androidx.fragment.app.DialogFragment

import androidx.lifecycle.ViewModelProvider
import com.example.gceolmcqs.databinding.ActivitySubscriptionBinding
import com.example.gceolmcqs.datamodels.CampayCredentials

import com.example.gceolmcqs.datamodels.PackageFormData
import com.example.gceolmcqs.datamodels.TransactionInfo

import com.example.gceolmcqs.fragments.PackagesDialogFragment
import com.example.gceolmcqs.fragments.PaymentMethodDialogFragment
import com.example.gceolmcqs.repository.RemoteDatabaseManager
import com.example.gceolmcqs.viewmodels.SubscriptionActivityViewModel
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext


class SubscriptionActivity: AppCompatActivity(),
    PaymentMethodDialogFragment.OnPaymentMethodDialogListeners,
    PackagesDialogFragment.PackageDialogListener{

    private var dialog: AlertDialog? = null

//    private var packagesDialog: DialogFragment? = null
    private var dialogFragment: DialogFragment? = null

    private var currentRefNum: String? = null

    private lateinit var viewModel: SubscriptionActivityViewModel
    private lateinit var binding: ActivitySubscriptionBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySubscriptionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val subjectName = intent.getStringExtra(MCQConstants.SUBJECT_NAME)
//        title = "$subjectName subscription"
        setupViewModel()
        setupViewObservers()
        checkInternetConnectivity()
//        queryPackagesFromRemoteRepo()
//        showPackagesDialog()
    }


    private fun initSubscriptionFormData(){
        val subjectIndex = intent.getIntExtra(MCQConstants.SUBJECT_INDEX, 0)
        val subjectName = intent.getStringExtra(MCQConstants.SUBJECT_NAME)!!
        viewModel.initSubscriptionFormData(subjectIndex, subjectName)
    }
    private fun checkInternetConnectivity(){
        val params = hashMapOf("" to "")
        ConnectivityTester.checkConnection(this, params, object: ConnectivityTester.OnTestConnectionListener{
            override fun onConnectionAvailable() {
                queryPackagesFromRemoteRepo()
            }

            override fun onConnectionUnavailable() {
                runOnUiThread {
                    showNetWorkErrorDialog()
                }
            }

        })
    }
    private fun queryPackagesFromRemoteRepo(){
        val params = hashMapOf<String, String>()
        val id = UtilityFunctions().getDeviceId(this)
        params[MCQConstants.USER_NAME] = id
        params[MCQConstants.PASS_WORD] = id
        viewModel.queryPackageTypesFromRemoteRepo(params, object: RemoteDatabaseManager.OnQueryListener{
            override fun onSuccess() {
                runOnUiThread {
                    binding.progressCircular.visibility = View.GONE
                    showPackagesDialog()
                }

            }

            override fun onError(error: String?) {
                //                cancel circular progress view
            }

        })
    }

    private fun setupViewModel() {
        viewModel = ViewModelProvider(this)[SubscriptionActivityViewModel::class.java]
        initSubscriptionFormData()
        viewModel.setMomoPayService(MomoPayService(this))

    }

    private fun setupViewObservers() {
        viewModel.packageUpdateStatus.observe(this){status ->

            status?.let{
                if (it){
//                    showPackageActivatedDialog()
                }

            }

        }

        viewModel.momoPartner.observe(this){
            when (it){
                MCQConstants.OPERATOR_MTN -> {
                    showRequestUserToPayDialog(MCQConstants.OPERATOR_MTN)
                }
                MCQConstants.OPERATOR_ORANGE -> {
                    showRequestUserToPayDialog(MCQConstants.OPERATOR_ORANGE)
                }
            }
        }


//        setMomoPayFlow()

    }

//    private fun setMomoPayFlow(){
//
//        viewModel.transactionStatus.observe(this) {
////            it.status?.let
//            it?.let{status ->
//                when(status) {
//                    MCQConstants.PENDING -> {
////                        showRequestUserToPayDialog()
//
//                    }
//                    MCQConstants.SUCCESSFUL -> {
//                        showPaymentReceivedDialog()
//
//                        CoroutineScope(Dispatchers.IO).launch {
//                            delay(2000)
//                            withContext(Dispatchers.Main){
//                                showActivatingPackageDialog()
////                                activateUserPackage()
//                            }
//                        }
//                    }
//                    MCQConstants.FAILED -> {
//                        showTransactionFailedDialog()
//                    }
//                    MCQConstants.NETWORK_ERROR -> {
//                        showNetWorkErrorDialog()
//                    }
//                }
//            }
//
//
//        }
//
//
//    }


    private fun showProcessingRequestDialog() {
        if (dialog != null){
            dialog?.dismiss()
        }
        dialog = AlertDialog.Builder(this).apply {
            setMessage(resources.getString(R.string.processing_request))
            setCancelable(false)
        }.create()
        dialog?.show()
    }

    private fun showActivatingPackageDialog() {
        if (dialog != null){
            dialog?.dismiss()
        }
        dialog = AlertDialog.Builder(this).apply {
            setMessage(resources.getString(R.string.activating_package_message))
            setCancelable(false)
        }.create()
        dialog?.show()
//        activateUserPackage()
    }

    private fun showRequestUserToPayDialog(momoPartner: String) {

        val dialogView = layoutInflater.inflate(R.layout.fragment_request_to_pay, null)
        val tvRequestToPayTitle: TextView = dialogView.findViewById(R.id.tvRequestToPayTitle)
        val tvRequestToPayMessage: TextView = dialogView.findViewById(R.id.tvRequestToPayMessage)
        val tvRequestToPaySubject: TextView =
            dialogView.findViewById(R.id.tvRequestToPaySubject)
        val tvRequestToPayPackageType: TextView =
            dialogView.findViewById(R.id.tvRequestToPayPackage)
        val tvRequestToPayPackagePrice: TextView =
            dialogView.findViewById(R.id.tvRequestToPayAmount)
//        val tvTransactionId: TextView = dialogView.findViewById(R.id.tvTransactionId)

//        viewModel.getMomoPartner() == MCQConstants.MTN_MOMO
        if (momoPartner == MCQConstants.OPERATOR_MTN) {
            tvRequestToPayTitle.setBackgroundColor(resources.getColor(R.color.mtn, null))
            tvRequestToPayMessage.text = resources.getString(R.string.mtn_request_to_pay_message)

        } else {
            tvRequestToPayTitle.setBackgroundColor(resources.getColor(R.color.orange, null))
            tvRequestToPayMessage.text = resources.getString(R.string.orange_request_to_pay_message)
        }

        tvRequestToPaySubject.text = viewModel.getSubjectName()
        tvRequestToPayPackageType.text = viewModel.getSubjectPackageType()
        tvRequestToPayPackagePrice.text = "${viewModel.getPackagePrice()} FCFA"
//        tvTransactionId.text = "Reference Number: $currentRefNum"

        if (dialog != null){
            dialog?.dismiss()
        }

        dialog = AlertDialog.Builder(this, R.style.CustomAlertDialog).apply {
            setView(dialogView)
            setCancelable(false)
        }.create()
        dialog?.show()

    }


    private fun showPackageActivatedDialog() {
        val view = layoutInflater.inflate(
            R.layout.package_activation_successful_dialog,
            null
        )
        val tvPackageActivationSuccessful: TextView =
            view.findViewById(R.id.tvPackageActivationSuccessful)
        val btnOk: View? = view.findViewById(R.id.btnOk)
        tvPackageActivationSuccessful.text =
            "${viewModel.getSubjectPackageType()} ${resources.getString(R.string.activated_successfully)}"

        if (dialog != null){
            dialog?.dismiss()
        }
        dialog = AlertDialog.Builder(this, R.style.CustomAlertDialog).apply {
            setView(view)
            setCancelable(false)
        }.create()
        btnOk?.setOnClickListener {
            dialog?.dismiss()
            exitActivity()
        }
        dialog?.show()
    }

    private fun showTransactionFailedDialog(error: String) {
        val view = layoutInflater.inflate(R.layout.package_activation_failed_dialog, null)
        val tvFailedMessage: TextView = view.findViewById(R.id.tvPackageActivationFailed)
        val tvFailReasons: TextView = view.findViewById(R.id.tvFailReason)
        val btnOk: View? = view.findViewById(R.id.btnOk)
        tvFailedMessage.text =
            "${resources.getString(R.string.failed_to_activate_package)} ${viewModel.getSubjectPackageType()} "
        tvFailReasons.text = resources.getString(R.string.possible_reasons, error)

        if (dialog != null){
            dialog?.dismiss()
        }
        dialog = AlertDialog.Builder(this, R.style.CustomAlertDialog).apply {
            setView(view)
            setCancelable(false)
        }.create()
        btnOk?.setOnClickListener {
            dialog?.dismiss()
            exitActivity()
        }

        dialog?.show()

    }

    private fun showNetWorkErrorDialog(){
        if (dialog != null){
            dialog?.dismiss()
        }
        dialog = AlertDialog.Builder(this).apply {
            setMessage(getString(R.string.verify_internet_connection))
            setPositiveButton(getString(R.string.ok)){_, _ ->
                exitActivity()

            }
            setCancelable(false)
        }.create()
        dialog?.show()
    }



    private fun showPaymentReceivedDialog(){
        if (dialog != null){
            dialog?.dismiss()
        }
        dialog = AlertDialog.Builder(this).apply {
            setMessage(resources.getString(R.string.payment_received))
        }.create()
        dialog?.show()
    }

    private fun displayInvoice(){
        val view = LayoutInflater.from(this).inflate(R.layout.subscription_summary_layout, null)
        val subjectName: TextView = view.findViewById(R.id.invoiceSubjectNameTv)
        val packageName: TextView = view.findViewById(R.id.invoicePackageNameTv)
        val packagePrice: TextView = view.findViewById(R.id.invoicePackagePriceTv)
        val momoNumber: TextView = view.findViewById(R.id.invoiceMomoNumberTv)
        val btnPay: View? = view.findViewById(R.id.btnPay)
        val btnCancel: View? = view.findViewById(R.id.btnCancel)

        subjectName.text = "${viewModel.getSubjectName()}"
        packageName.text = "${viewModel.getSubjectPackageType()}"
        packagePrice.text = "${viewModel.getPackagePrice()} FCFA"
        momoNumber.text = "${viewModel.getMomoNumber()}"


        if (dialog != null){
            dialog?.dismiss()
        }

        dialog = AlertDialog.Builder(this, R.style.CustomAlertDialog).apply{
            setView(view)
            setCancelable(false)
        }.create()

        btnPay?.setOnClickListener {
            dialog?.dismiss()
//            showProcessingRequestDialog()
//            queryCampayCredentials()

            initiateNewTransaction()
        }
        btnCancel?.setOnClickListener {
            dialog?.dismiss()
            exitActivity()
        }
        dialog?.show()
    }

    private fun queryCampayCredentials(){
        val id = UtilityFunctions().getDeviceId(this)
        val params = hashMapOf("id" to id)
        viewModel.queryCampayCredentials(params, object: RemoteDatabaseManager.OnQueryCampayCredentialsListener{
            override fun onSuccess(campayCredentials: CampayCredentials) {
                println(campayCredentials)
                viewModel.initiatePayment(campayCredentials)
            }

            override fun onError(error: String?) {
                Log.d(SubscriptionActivity::class.simpleName, error!!)
            }
        })
    }

    private fun showPackagesDialog(){
        if (dialogFragment != null){
            dialogFragment?.dismiss()
        }
        dialogFragment = PackagesDialogFragment.newInstance()
        dialogFragment?.show(supportFragmentManager, null)
    }

    private fun showPaymentMethodDialog() {
        if (dialogFragment != null){
            dialogFragment?.dismiss()
        }
        dialogFragment = PaymentMethodDialogFragment.newInstance()
        dialogFragment?.isCancelable = false
        dialogFragment?.show(supportFragmentManager, null)
    }

    private fun displayEnterMomoNumberDialog(){
        val view = layoutInflater.inflate(R.layout.momo_number_dialog, null)
        val etMoMoNumber: TextInputEditText = view.findViewById(R.id.etMomoNumber)
        val btnNext: View? = view.findViewById(R.id.btnNext)
        val btnCancel: View? = view.findViewById(R.id.btnCancel)

        if (dialog != null){
            dialog?.dismiss()
        }
        dialog = AlertDialog.Builder(this, R.style.CustomAlertDialog).apply {
            setView(view)
            setCancelable(false)
        }.create()

        btnNext?.isEnabled = false

        btnNext?.setOnClickListener {
            dialog?.dismiss()
            displayInvoice()
        }

        btnCancel?.setOnClickListener {
            dialog?.dismiss()
            exitActivity()
        }

        dialog?.show()

        etMoMoNumber.doOnTextChanged { text, _, _, _ ->
            if(text.toString().isNotEmpty() && text.toString().length == 9){
                viewModel.updateMomoNumber(text.toString())
                btnNext?.isEnabled = true

            }else{
                btnNext?.isEnabled = false
            }
        }
    }

//    private fun activateUserPackage() {
//        viewModel.activateSubjectPackage(UtilityFunctions().getDeviceId(this), object: RemoteDatabaseManager.OnUpdateListener{
//            override fun onUpdateSuccessful() {
//                runOnUiThread {
//                    showPackageActivatedDialog()
//                }
//            }
//
//            override fun onError(error: String?) {
//
//            }
//
//
//        })
//    }

    override fun onPackageDialogNextButtonClicked() {
        showPaymentMethodDialog()
    }

    override fun onPackageDialogCancelButtonClicked() {
        exitActivity()
    }

    override fun onPackageItemSelected(packageFormData: PackageFormData) {
        viewModel.updateSubscriptionPackageTypePriceAndDuration(packageFormData)
    }

    private fun exitActivity(){
        finish()
    }



    override fun onPaymentMethodNextButtonClicked() {
        displayEnterMomoNumberDialog()
    }

    override fun onPaymentTypeSelected(momoPartner: String) {
        viewModel.updateMoMoPartner(momoPartner)
    }

    override fun onPaymentMethodCancelButtonClicked(){
        exitActivity()
    }

    private fun initiateNewTransaction(){
        val id = UtilityFunctions().getDeviceId(this)
        val params = hashMapOf("id" to id)
        viewModel.initiateNewTransaction(params, object: CustomPaySystem.CreateTransactionListener{
            override fun onTransactionCreated(result: TransactionInfo) {
                runOnUiThread {
                    showPendingTransactionDialog(result)
                    params["transactionUUid"] = result.transactionUUid
                    checkForTransactionStatusChange(result.transactionStatus, params)
                }
            }

            override fun onCreateTransactionFailed(error: String) {
                runOnUiThread {
                    showTransactionFailedDialog(error)
                }
            }

        })

    }

    private fun showPendingTransactionDialog(transactionInfo: TransactionInfo) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_pending_transaction, null)

        val tvPendingTransactionTitle: TextView = dialogView.findViewById(R.id.tvPendingTransactionTitle)
        val tvPendingTransactionStatus: TextView = dialogView.findViewById(R.id.tvPendingTransactionStatus)
        val tvPaymentMessage: TextView = dialogView.findViewById(R.id.tvPaymentMessage)
        val tvTransactionUuid: TextView = dialogView.findViewById(R.id.tvTransactionUuid)
        val btnCopyUuid: MaterialButton = dialogView.findViewById(R.id.btnCopyUuid)
//        val btnOk: MaterialButton = dialogView.findViewById(R.id.btnOk)

        tvPendingTransactionTitle.text = "${transactionInfo.transactionStatus} TRANSACTION"
        tvPendingTransactionStatus.text = "Selected Package: ${transactionInfo.packageName}"

        val userMomoNumber = viewModel.getMomoNumber() ?: ""

        val htmlInstruction = "Send <b>${transactionInfo.amountToPay} FCFA</b> From Sender account: <b>$userMomoNumber</b> To Receiver: <b>${transactionInfo.depositAccountNumber}</b> (<b>${transactionInfo.depositAccountName}</b>)."
        tvPaymentMessage.text = Html.fromHtml(htmlInstruction, Html.FROM_HTML_MODE_LEGACY)

        tvTransactionUuid.text = transactionInfo.transactionUUid

        btnCopyUuid.setOnClickListener {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("Transaction Unique ID", transactionInfo.transactionUUid)
            clipboard.setPrimaryClip(clip)
            Toast.makeText(this, "Transaction Unique ID copied to clipboard", Toast.LENGTH_SHORT).show()
        }

        if (dialog != null) {
            dialog?.dismiss()
        }

        dialog = AlertDialog.Builder(this, R.style.CustomAlertDialog).apply {
            setView(dialogView)
            setCancelable(false)
        }.create()

        dialog?.setCanceledOnTouchOutside(false)

//        btnOk.setOnClickListener {
//            dialog?.dismiss()
//        }

        dialog?.show()
    }

    private fun checkForTransactionStatusChange(status: String, params: HashMap<String, String>){
        viewModel.checkForTransactionStatusChange(status, params, object: CustomPaySystem.TransactionStatusChangeListener{
            override fun onTransactionPending() {

            }

            override fun onTransactionFailed(message:String) {
                runOnUiThread {
                    showTransactionFailedDialog(message)
                }
            }

            override fun onTransactionSuccessful() {
                runOnUiThread {
//                    showPaymentReceivedDialog()
                    showPaymentReceivedDialog()

                    CoroutineScope(Dispatchers.IO).launch {
                        delay(2000)
                        withContext(Dispatchers.Main){
//                            showActivatingPackageDialog()
                            viewModel.syncSubscriptionDataFromRemote(this@SubscriptionActivity) {
                                runOnUiThread {
                                    showPackageActivatedDialog()
                                }
                            }
//                                activateUserPackage()
                        }
                    }

//                    showActivatingPackageDialog()
//                    viewModel.syncSubscriptionDataFromRemote(this@SubscriptionActivity) {
//                        runOnUiThread {
//                            showPackageActivatedDialog()
//                        }
//                    }
                }
            }

        })
    }

    companion object{
        fun getIntent(context: Context, subjectIndex: Int, subjectName: String): Intent {
            val intent = Intent(context, SubscriptionActivity::class.java)
            intent.putExtra(MCQConstants.SUBJECT_INDEX, subjectIndex)
            intent.putExtra(MCQConstants.SUBJECT_NAME, subjectName)
            return intent
        }
    }
}