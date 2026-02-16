package com.samanbrar.sklabruns2.ui.start

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import androidx.fragment.app.Fragment
import com.samanbrar.sklabruns2.R

class StartFragment : Fragment(R.layout.fragment_start) {
    private lateinit var spinnerInput: Spinner
    private lateinit var spinnerActivity: Spinner
    private lateinit var btnStart: Button

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        spinnerInput = view.findViewById(R.id.spinnerInputType)
        spinnerActivity = view.findViewById(R.id.spinnerActivityType)
        btnStart = view.findViewById(R.id.btnStart)

        // Input Type (e.g., Manual, GPS, Automatic)
        spinnerInput.adapter = ArrayAdapter.createFromResource(
            requireContext(),
            R.array.input_types,
            android.R.layout.simple_spinner_item
        ).also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
        spinnerInput.setSelection(0) // default Manual

        // Activity Type (Running, Walking, … from arrays.xml)
        spinnerActivity.adapter = ArrayAdapter.createFromResource(
            requireContext(),
            R.array.activity_types,
            android.R.layout.simple_spinner_item
        ).also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }

        btnStart.setOnClickListener {
            val inputTypePos = spinnerInput.selectedItemPosition   // 0..2
            val activityTypePos = spinnerActivity.selectedItemPosition // 0..13..

            val ctx = requireContext()
            val intent = if (inputTypePos == INPUT_TYPE_MANUAL) {
                Intent(ctx, ManualEntryActivity::class.java)
            } else {
                // GPS or Automatic → open Map activity in both cases
                Intent(ctx, MapDisplayActivity::class.java)
            }
            // MapDisplayActivity should be able to know whether started from gps or automatic
            intent.putExtra(MapDisplayActivity.EXTRA_INPUT_TYPE, inputTypePos)
            intent.putExtra(MapDisplayActivity.EXTRA_ACTIVITY_TYPE, activityTypePos)
            startActivity(intent)
        }
    }
}
