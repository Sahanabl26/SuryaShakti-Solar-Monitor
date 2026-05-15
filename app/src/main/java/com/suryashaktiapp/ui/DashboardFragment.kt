package com.suryashaktiapp.ui

import android.Manifest
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.suryashaktiapp.R
import com.suryashaktiapp.databinding.FragmentDashboardBinding
import com.suryashaktiapp.utils.NotificationHelper
import com.suryashaktiapp.viewmodel.EnergyViewModel
import java.text.SimpleDateFormat
import java.util.*

class DashboardFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null

    private val binding get() = _binding!!

    private val viewModel: EnergyViewModel
            by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        _binding =
            FragmentDashboardBinding.inflate(
                inflater,
                container,
                false
            )

        return binding.root
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {

        super.onViewCreated(
            view,
            savedInstanceState
        )

        setupDate()

        setupPieChart()

        observeData()

        // Notification Permission
        if (
            Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.TIRAMISU
        ) {

            requestPermissions(
                arrayOf(
                    Manifest.permission.POST_NOTIFICATIONS
                ),
                100
            )
        }

        binding.btnAchievements
            .setOnClickListener {

                findNavController().navigate(
                    R.id.achievementsFragment
                )
            }

        binding.btnAbout
            .setOnClickListener {

                findNavController().navigate(
                    R.id.aboutFragment
                )
            }

        binding.btnPmSurya
            .setOnClickListener {

                findNavController().navigate(
                    R.id.pmSuryaGharFragment
                )
            }
    }

    private fun setupDate() {

        val format = SimpleDateFormat(
            "EEEE, dd MMM yyyy",
            Locale.getDefault()
        )

        binding.tvDate.text =
            format.format(Date())
    }

    private fun setupPieChart() {

        binding.pieChartScore.apply {

            description.isEnabled = false

            legend.isEnabled = false

            isRotationEnabled = false

            isDrawHoleEnabled = true

            holeRadius = 78f

            transparentCircleRadius = 82f

            setHoleColor(
                Color.parseColor("#1E1E1E")
            )

            setTouchEnabled(false)

            setDrawEntryLabels(false)
        }
    }

    private fun updateProgressRing(
        generated: Float,
        consumed: Float
    ) {

        val score =
            if (consumed > 0f) {

                ((generated / consumed) * 100)
                    .toInt()
                    .coerceAtMost(100)

            } else {
                0
            }

        val entries = listOf(

            PieEntry(
                score.toFloat(),
                "Solar"
            ),

            PieEntry(
                (100 - score).toFloat(),
                "Grid"
            )
        )

        val dataSet = PieDataSet(
            entries,
            ""
        ).apply {

            colors = listOf(
                Color.parseColor("#00E676"),
                Color.parseColor("#2E2E2E")
            )

            setDrawValues(false)

            sliceSpace = 2f
        }

        binding.pieChartScore.apply {

            data = PieData(dataSet)

            centerText = "$score%"

            setCenterTextSize(24f)

            setCenterTextColor(Color.WHITE)

            animateY(1000)

            invalidate()
        }

        binding.tvScoreLabel.text =
            "Solar Independence: $score%"

        val color = when {

            score >= 75 ->
                "#00E676"

            score >= 50 ->
                "#FFD600"

            else ->
                "#FF6D00"
        }

        binding.tvScoreLabel.setTextColor(
            Color.parseColor(color)
        )
    }

    private fun observeData() {

        viewModel.allLogs.observe(
            viewLifecycleOwner
        ) { logs ->

            if (logs.isNotEmpty()) {

                val latest = logs.last()

                binding.tvGenerated.text =
                    "%.2f kWh".format(
                        latest.generatedKwh
                    )

                binding.tvConsumed.text =
                    "%.2f kWh".format(
                        latest.consumedKwh
                    )

                binding.tvSavings.text =
                    "₹%.2f".format(
                        latest.netSavingsRupees
                    )

                binding.tvBattery.text =
                    "%.0f%%".format(
                        latest.batteryLevel
                    )

                updateProgressRing(
                    latest.generatedKwh,
                    latest.consumedKwh
                )

                // Log Added Notification
                NotificationHelper.showDailyReminder(
                    requireContext()
                )

                // Battery Alert
                if (latest.batteryLevel < 20f) {

                    NotificationHelper
                        .showBatteryLowAlert(
                            requireContext(),
                            latest.batteryLevel
                        )
                }

                // Export Alert
                if (latest.exportedKwh > 0) {

                    binding.cardExport.visibility =
                        View.VISIBLE

                    binding.tvExport.text =
                        "You exported ${
                            "%.2f".format(
                                latest.exportedKwh
                            )
                        } kWh to grid! " +
                                "Est. credit: ₹${
                                    "%.2f".format(
                                        latest.exportedKwh * 3.5f
                                    )
                                }"

                    NotificationHelper
                        .showOverGenerationAlert(
                            requireContext(),
                            latest.exportedKwh
                        )

                } else {

                    binding.cardExport.visibility =
                        View.GONE
                }

                // High Usage Alert
                if (
                    latest.consumedKwh >
                    latest.generatedKwh
                ) {

                    NotificationHelper
                        .showHighUsageAlert(
                            requireContext(),
                            latest.consumedKwh,
                            latest.generatedKwh
                        )
                }

            } else {

                updateProgressRing(0f, 1f)
            }

            binding.tvSuggestion.text =
                viewModel.getPeakSuggestion()
        }

        viewModel.totalSavings.observe(
            viewLifecycleOwner
        ) { total ->

            binding.tvTotalSavings.text =
                "₹%.2f".format(total ?: 0f)
        }
    }

    override fun onDestroyView() {

        super.onDestroyView()

        _binding = null
    }
}