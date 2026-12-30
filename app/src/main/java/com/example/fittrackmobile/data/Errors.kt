package com.example.fittrackmobile.data

import com.example.fittrackmobile.R
import kotlinx.coroutines.CancellationException

fun Exception.messageId(): Int {
    if (this is CancellationException) throw this
    if (this is UnsupportedSets) return R.string.sets_unsupported
    if (this is UnconfirmedSets) return R.string.sets_unconfirmed
    if (this !is ApiError) return R.string.network_failed
    return when (status) {
        400 -> R.string.invalid_fields
        401 -> R.string.wrong_credentials
        403 -> if (verification) R.string.verify_needed else R.string.forbidden
        404 -> R.string.not_found
        409 -> R.string.conflict
        429 -> R.string.rate_limit
        503 -> R.string.unavailable
        else -> R.string.network_failed
    }
}
