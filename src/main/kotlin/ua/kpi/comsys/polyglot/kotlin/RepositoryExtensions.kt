package ua.kpi.comsys.polyglot.kotlin

import ua.kpi.comsys.polyglot.java.JavaRateRepository

/** Visible from Java as `RepositoryExtensionsKt.formattedHeader(repository)`. */
fun JavaRateRepository.formattedHeader(): String = "[PROVIDER: ${JavaRateRepository.MODULE_CODE}]"
