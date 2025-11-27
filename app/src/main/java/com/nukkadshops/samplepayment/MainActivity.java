package com.nukkadshops.samplepayment;

import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.nukkadshops.pinelabs.data.models.CancelRequest;
import com.nukkadshops.pinelabs.data.models.StatusRequest;
import com.nukkadshops.pinelabs.data.models.UploadRequest;
import com.nukkadshops.pinelabs.data.models.VoidRequest;
import com.nukkadshops.pinelabs.sdk.PaymentConfig;
import com.nukkadshops.pinelabs.viewmodels.PaymentViewModel;
import com.nukkadshops.pinelabs.viewmodels.VoidViewModel;

public class MainActivity extends AppCompatActivity {

    EditText amountEt, txnIdEt;
    private long savedPtr = 0;

    Button uploadBtn, statusBtn, cancelBtn, voidBtn;
    TextView resultTv;

    PaymentViewModel paymentViewModel;
    VoidViewModel voidViewModel;

    private static final String TAG = "MARK03_TESTER";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        amountEt = findViewById(R.id.amountEt);
        txnIdEt = findViewById(R.id.txnIdEt);
        uploadBtn = findViewById(R.id.uploadBtn);
        statusBtn = findViewById(R.id.statusBtn);
        cancelBtn = findViewById(R.id.cancelBtn);
        voidBtn = findViewById(R.id.voidBtn);
        resultTv = findViewById(R.id.resultTv);

        // ⭐ Use BASE_URL from Gradle BuildConfig
        String baseUrl = BuildConfig.BASE_URL;

        // ⭐ PaymentConfig
        PaymentConfig config = new PaymentConfig(
                baseUrl,                // BASE URL from gradle
                29610,                 // merchantId
                1013483,               // clientId
                "1221258",             // storeId
                "a4c9741b-2889-47b8-be2f-ba42081a246e", // token
                "tony",                // userId
                3                      // timeout
        );

        PayFactory factory = new PayFactory(config);

        paymentViewModel = new ViewModelProvider(this, factory)
                .get(PaymentViewModel.class);

        voidViewModel = new ViewModelProvider(this, factory)
                .get(VoidViewModel.class);

        observeData();
        setupButtons(config);
    }

    private void setupButtons(PaymentConfig config) {

        uploadBtn.setOnClickListener(v -> {

            UploadRequest req = new UploadRequest(
                    txnIdEt.getText().toString(),   // TransactionNumber
                    1,                              // SequenceNumber
                    "1",                            // AllowedPaymentMode
                    amountEt.getText().toString(),  // Amount
                    config.userId,                  // UserID
                    config.merchantId,              // MerchantID
                    config.securityToken,           // SecurityToken
                    config.storeId,                 // StoreID
                    config.clientId,                // ClientId
                    config.timeout                  // AutoCancelDuration
            );

            Toast.makeText(this, "Uploading Payment...", Toast.LENGTH_SHORT).show();
            paymentViewModel.uploadPayment(req);
        });

        statusBtn.setOnClickListener(v -> {

            StatusRequest req = new StatusRequest(
                    config.merchantId,
                    config.securityToken,
                    config.storeId,
                    config.clientId,
                    savedPtr
            );

            Toast.makeText(this, "Checking Status...", Toast.LENGTH_SHORT).show();
            paymentViewModel.checkStatus(req);
        });

        cancelBtn.setOnClickListener(v -> {

            CancelRequest req = new CancelRequest(
                    config.storeId,
                    config.clientId,
                    config.merchantId,
                    config.securityToken,
                    savedPtr,
                    amountEt.getText().toString(),
                    true
            );

            Toast.makeText(this, "Cancelling Payment...", Toast.LENGTH_SHORT).show();
            paymentViewModel.cancelPayment(req);
        });

        voidBtn.setOnClickListener(v -> {

            VoidRequest req = new VoidRequest(
                    txnIdEt.getText().toString(),   // TransactionNumber
                    1,                              // SequenceNumber
                    "1",                            // AllowedPaymentMode
                    amountEt.getText().toString(),  // Amount
                    config.userId,                  // UserID
                    config.merchantId,              // MerchantID
                    config.securityToken,           // SecurityToken
                    config.storeId,                 // StoreID
                    config.clientId,                // ClientId
                    1,                              // TxnType
                    savedPtr                        // Original PTR
            );

            Toast.makeText(this, "Voiding Payment...", Toast.LENGTH_SHORT).show();
            voidViewModel.voidPayment(req);
        });
    }

    private void observeData() {

        paymentViewModel.ptr.observe(this, p -> {
            savedPtr = p;
            Log.d(TAG, "PTR updated: " + p);
            Toast.makeText(this, "PTR Saved: " + p, Toast.LENGTH_SHORT).show();
        });

        paymentViewModel.uploadResponse.observe(this, res -> {
            resultTv.setText("Upload Response:\n" + res);
        });

        paymentViewModel.statusResponse.observe(this, res -> {
            resultTv.setText("Status Response:\n" + res);
        });

        paymentViewModel.cancelResponse.observe(this, res -> {
            resultTv.setText("Cancel Response:\n" + res.rm);
        });

        voidViewModel.res1.observe(this, res -> {
            resultTv.setText("Void Response:\n" + res);
        });
    }
}