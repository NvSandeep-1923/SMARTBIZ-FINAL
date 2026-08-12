package com.smartbiz.app.security

import com.smartbiz.app.data.model.UserRole

enum class Permission {
    // Navigation / Dashboard
    VIEW_OWNER_DASHBOARD,
    VIEW_WORKER_DASHBOARD,
    VIEW_CUSTOMER_DASHBOARD,

    // Product & Inventory Management
    MANAGE_INVENTORY,
    ADD_STOCK,
    CREATE_PRODUCT,
    EDIT_PRODUCT,
    DELETE_PRODUCT,

    // Analytics & Business Settings
    VIEW_BUSINESS_OVERVIEW,
    VIEW_PROFIT_METRICS,
    VIEW_ANALYTICS,
    MANAGE_BUSINESS_SETTINGS,
    MANAGE_STAFF,

    // Finance & Customer Ledger
    VIEW_FINANCE,
    VIEW_ALL_CUSTOMERS,
    VIEW_ALL_CUSTOMER_FINANCE,
    VIEW_CUSTOMER_RISK,
    RECORD_CUSTOMER_PAYMENT,

    // Operations & Sales
    PROCESS_SALE,
    CREATE_INVOICE,
    VIEW_ALL_ORDERS,
    UPDATE_ORDER_STATUS,
    PRODUCT_LOOKUP,

    // Customer Shopping
    SHOP_PRODUCTS,
    CHECKOUT,
    VIEW_OWN_ORDERS,
    VIEW_OWN_INVOICES,
    VIEW_OWN_CREDIT,
    MANAGE_OWN_PROFILE
}

object RBACManager {

    private val ownerPermissions = setOf(
        Permission.VIEW_OWNER_DASHBOARD,
        Permission.MANAGE_INVENTORY,
        Permission.ADD_STOCK,
        Permission.CREATE_PRODUCT,
        Permission.EDIT_PRODUCT,
        Permission.DELETE_PRODUCT,
        Permission.VIEW_BUSINESS_OVERVIEW,
        Permission.VIEW_PROFIT_METRICS,
        Permission.VIEW_ANALYTICS,
        Permission.MANAGE_BUSINESS_SETTINGS,
        Permission.MANAGE_STAFF,
        Permission.VIEW_FINANCE,
        Permission.VIEW_ALL_CUSTOMERS,
        Permission.VIEW_ALL_CUSTOMER_FINANCE,
        Permission.VIEW_CUSTOMER_RISK,
        Permission.RECORD_CUSTOMER_PAYMENT,
        Permission.PROCESS_SALE,
        Permission.CREATE_INVOICE,
        Permission.VIEW_ALL_ORDERS,
        Permission.UPDATE_ORDER_STATUS,
        Permission.PRODUCT_LOOKUP,
        Permission.MANAGE_OWN_PROFILE
    )

    private val workerPermissions = setOf(
        Permission.VIEW_WORKER_DASHBOARD,
        Permission.PRODUCT_LOOKUP,
        Permission.PROCESS_SALE,
        Permission.CREATE_INVOICE,
        Permission.VIEW_ALL_ORDERS,
        Permission.UPDATE_ORDER_STATUS,
        Permission.VIEW_ALL_CUSTOMERS,
        Permission.RECORD_CUSTOMER_PAYMENT,
        Permission.MANAGE_OWN_PROFILE
    )

    private val customerPermissions = setOf(
        Permission.VIEW_CUSTOMER_DASHBOARD,
        Permission.PRODUCT_LOOKUP,
        Permission.SHOP_PRODUCTS,
        Permission.CHECKOUT,
        Permission.VIEW_OWN_ORDERS,
        Permission.VIEW_OWN_INVOICES,
        Permission.VIEW_OWN_CREDIT,
        Permission.MANAGE_OWN_PROFILE
    )

    fun getPermissions(role: UserRole?): Set<Permission> {
        return when (role) {
            UserRole.BUSINESS_OWNER -> ownerPermissions
            UserRole.SHOP_WORKER -> workerPermissions
            UserRole.CUSTOMER -> customerPermissions
            null -> emptySet()
        }
    }

    fun hasPermission(role: UserRole?, permission: Permission): Boolean {
        return getPermissions(role).contains(permission)
    }

    fun verifyPermission(role: UserRole?, permission: Permission) {
        if (!hasPermission(role, permission)) {
            throw SecurityException("Access Denied: Role ${role?.name ?: "UNAUTHENTICATED"} does not possess permission ${permission.name}")
        }
    }
}
