package com.smartbiz.app.di

import com.smartbiz.app.data.repository.AuthRepository
import com.smartbiz.app.data.repository.AuthRepositoryImpl
import com.smartbiz.app.data.repository.CustomerRepository
import com.smartbiz.app.data.repository.CustomerRepositoryImpl
import com.smartbiz.app.data.repository.CustomerFinanceRepository
import com.smartbiz.app.data.repository.CustomerFinanceRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(
        authRepositoryImpl: AuthRepositoryImpl
    ): AuthRepository

    @Binds
    @Singleton
    abstract fun bindCustomerRepository(
        customerRepositoryImpl: CustomerRepositoryImpl
    ): CustomerRepository

    @Binds
    @Singleton
    abstract fun bindCustomerFinanceRepository(
        customerFinanceRepositoryImpl: CustomerFinanceRepositoryImpl
    ): CustomerFinanceRepository
}
