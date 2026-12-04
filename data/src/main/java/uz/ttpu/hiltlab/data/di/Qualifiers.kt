package uz.ttpu.hiltlab.data.di

import javax.inject.Qualifier

// Q14: two OkHttpClients -> the TYPE is no longer enough to tell them apart.
@Qualifier @Retention(AnnotationRetention.BINARY) annotation class ApiClient
@Qualifier @Retention(AnnotationRetention.BINARY) annotation class DownloadClient

// Q15: configuration and threading, the two things tests most want to replace.
@Qualifier @Retention(AnnotationRetention.BINARY) annotation class BaseUrl
@Qualifier @Retention(AnnotationRetention.BINARY) annotation class IoDispatcher
