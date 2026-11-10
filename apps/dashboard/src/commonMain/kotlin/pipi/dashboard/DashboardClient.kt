package pipi.dashboard

import pipi.dashboard.api.DashboardSnapshot

expect suspend fun fetchDashboard(): DashboardSnapshot
