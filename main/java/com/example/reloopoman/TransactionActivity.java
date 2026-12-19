package com.example.reloopoman;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.Locale;

public class TransactionActivity extends AppCompatActivity {

    private Spinner spinnerMaterial;
    private EditText etWeight;
    private Button btnCalculate, btnReportView, btnClose;
    private TextView tvRewardResult, tvReportOutput;
    private DatabaseReference transRef;
    private String currentUsername;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transaction);

        spinnerMaterial = findViewById(R.id.spinnerTransMaterial);
        etWeight = findViewById(R.id.etTransWeight);
        btnCalculate = findViewById(R.id.btnCalculate);
        btnReportView = findViewById(R.id.btnTransReportView);
        btnClose = findViewById(R.id.btnCloseApp);
        tvRewardResult = findViewById(R.id.tvRewardResult);
        tvReportOutput = findViewById(R.id.tvTransReportOutput);

        currentUsername = getIntent().getStringExtra("USERNAME");
        if (currentUsername == null) currentUsername = "Guest";

        transRef = FirebaseDatabase.getInstance().getReference("Transactions");

        // Material options with rates (OMR per Kg)
        String[] materials = {
                "Plastic (0.150 OMR/kg)",
                "Aluminum (0.450 OMR/kg)",
                "Paper & Cardboard (0.100 OMR/kg)",
                "Electronic Waste (0.800 OMR/kg)",
                "Glass (0.120 OMR/kg)"
        };
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, materials);
        spinnerMaterial.setAdapter(adapter);

        // CALCULATE & SUBMIT button
        btnCalculate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                calculateAndSave();
            }
        });

        // REPORT VIEW button
        btnReportView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                loadTransactionsReport();
            }
        });

        // CLOSE button
        btnClose.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finishAffinity(); // Closes all screens cleanly
            }
        });
    }

    private void calculateAndSave() {
        String weightStr = etWeight.getText().toString().trim();
        if (TextUtils.isEmpty(weightStr)) {
            etWeight.setError("Please enter weight in Kg");
            etWeight.requestFocus();
            return;
        }

        double weight = Double.parseDouble(weightStr);
        if (weight <= 0) {
            etWeight.setError("Weight must be greater than 0");
            return;
        }

        int pos = spinnerMaterial.getSelectedItemPosition();
        double[] rates = {0.150, 0.450, 0.100, 0.800, 0.120};
        String selectedMaterial = spinnerMaterial.getSelectedItem().toString();
        double totalReward = weight * rates[pos];

        String formattedReward = String.format(Locale.US, "%.3f", totalReward);
        tvRewardResult.setText("Total Reward: " + formattedReward + " OMR");

        // Save transaction to Firebase
        String transId = transRef.push().getKey();
        HashMap<String, Object> map = new HashMap<>();
        map.put("username", currentUsername);
        map.put("material", selectedMaterial);
        map.put("weightKg", weight);
        map.put("rewardOMR", formattedReward);

        if (transId != null) {
            transRef.child(transId).setValue(map).addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    Toast.makeText(TransactionActivity.this, "Transaction Saved to Firebase!", Toast.LENGTH_SHORT).show();
                    etWeight.setText("");
                }
            });
        }
    }

    private void loadTransactionsReport() {
        transRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists()) {
                    tvReportOutput.setText("No recycling transactions recorded yet.");
                    return;
                }
                StringBuilder sb = new StringBuilder("=== RECYCLING TRANSACTIONS REPORT ===\n\n");
                for (DataSnapshot item : snapshot.getChildren()) {
                    String user = item.child("username").getValue(String.class);
                    String mat = item.child("material").getValue(String.class);
                    Object w = item.child("weightKg").getValue();
                    String rew = item.child("rewardOMR").getValue(String.class);
                    sb.append("User: ").append(user)
                            .append("\nMaterial: ").append(mat)
                            .append("\nWeight: ").append(w).append(" kg | Reward: ").append(rew).append(" OMR\n\n");
                }
                tvReportOutput.setText(sb.toString());
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(TransactionActivity.this, "Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}