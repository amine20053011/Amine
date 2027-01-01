package com.example.auth

import android.content.Context
import android.util.Patterns
import com.example.R
import com.example.data.ADMIN_EMAIL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private fun mapAuthFailure(error: Exception): String {
    val code = (error as? FirebaseAuthException)?.errorCode.orEmpty()
    return when (code) {
        "ERROR_INVALID_EMAIL" -> "صيغة البريد الإلكتروني غير صحيحة."
        "ERROR_WEAK_PASSWORD" -> "كلمة المرور ضعيفة، يجب أن تكون 6 أحرف على الأقل."
        "ERROR_EMAIL_ALREADY_IN_USE" -> "هذا البريد مسجّل مسبقاً، اختر تسجيل الدخول بدلاً من ذلك."
        "ERROR_USER_NOT_FOUND",
        "ERROR_WRONG_PASSWORD",
        "ERROR_INVALID_CREDENTIAL" -> "البريد الإلكتروني أو كلمة المرور غير صحيحة."
        "ERROR_USER_DISABLED" -> "تم تعطيل هذا الحساب."
        "ERROR_TOO_MANY_REQUESTS" -> "محاولات كثيرة متتالية، انتظر قليلاً ثم أعد المحاولة."
        else -> error.localizedMessage ?: "تعذّر إكمال العملية، تحقق من اتصال الإنترنت."
    }
}

fun signUpWithEmail(
    context: Context,
    firstName: String,
    lastName: String,
    username: String,
    email: String,
    password: String,
    scope: CoroutineScope,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    val cleanFirst = firstName.trim()
    val cleanLast = lastName.trim()
    val cleanUser = username.trim().removePrefix("@")
    val cleanEmail = email.trim()

    when {
        cleanFirst.isEmpty() -> return onError("يرجى إدخال الاسم.")
        cleanLast.isEmpty() -> return onError("يرجى إدخال اللقب.")
        cleanUser.length < 3 -> return onError("اسم المستخدم يجب أن يكون 3 أحرف على الأقل.")
        !Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches() -> return onError("يرجى إدخال بريد إلكتروني صحيح.")
        cleanEmail.equals(ADMIN_EMAIL, ignoreCase = true) -> return onError("حساب الأدمن يُسجّل عبر زر Google فقط.")
        password.length < 6 -> return onError("كلمة المرور يجب أن تكون 6 أحرف على الأقل.")
    }

    val fullLabel = "$cleanFirst $cleanLast (@$cleanUser)".take(100)

    scope.launch {
        try {
            val result = Firebase.auth
                .createUserWithEmailAndPassword(cleanEmail, password)
                .await()
            val account = result.user ?: throw IllegalStateException("تعذّر إنشاء الحساب.")

            account.updateProfile(
                userProfileChangeRequest { displayName = fullLabel }
            ).await()

            val db = FirebaseFirestore.getInstance(
                context.applicationContext.getString(R.string.firestore_database_id)
            )
            db.collection("users").document(account.uid).set(
                mapOf(
                    "userId" to account.uid,
                    "displayName" to fullLabel,
                    "email" to cleanEmail.take(150),
                    "vipEnabled" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            onSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            onError(mapAuthFailure(e))
        }
    }
}

fun signInWithEmail(
    email: String,
    password: String,
    scope: CoroutineScope,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    val cleanEmail = email.trim()
    when {
        !Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches() -> return onError("يرجى إدخال بريد إلكتروني صحيح.")
        cleanEmail.equals(ADMIN_EMAIL, ignoreCase = true) -> return onError("حساب الأدمن يُسجّل عبر زر Google فقط.")
        password.isEmpty() -> return onError("يرجى إدخال كلمة المرور.")
    }

    scope.launch {
        try {
            Firebase.auth
                .signInWithEmailAndPassword(cleanEmail, password)
                .await()
            onSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            onError(mapAuthFailure(e))
        }
    }
}
