import os
import re
import pytest

PROJECT_ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))

class TestDefensiveSecurityCompliance:
    def test_sec_001_no_hardcoded_supabase_service_keys(self):
        """SEC-001: Ensure Supabase service_role keys are not hardcoded in client source."""
        pattern = re.compile(r'eyJ[A-Za-z0-9-_=]+\.[A-Za-z0-9-_=]+\.[A-Za-z0-9-_=]+')
        found_leaks = []
        
        web_src = os.path.join(PROJECT_ROOT, "SMARTBIZ - WEB", "web", "src")
        for root, _, files in os.walk(web_src):
            for file in files:
                if file.endswith(('.ts', '.tsx', '.js', '.jsx')):
                    filepath = os.path.join(root, file)
                    with open(filepath, 'r', encoding='utf-8', errors='ignore') as f:
                        content = f.read()
                        if "service_role" in content:
                            found_leaks.append(filepath)
        
        assert len(found_leaks) == 0, f"Potential service role leaks found in: {found_leaks}"

    def test_sec_002_schema_rls_enabled_all_tables(self):
        """SEC-002: Verify schema.sql explicitly enables ROW LEVEL SECURITY on all public tables."""
        schema_path = os.path.join(PROJECT_ROOT, "supabase", "schema.sql")
        with open(schema_path, 'r', encoding='utf-8') as f:
            sql = f.read()
        
        expected_rls_tables = ["businesses", "profiles", "products", "inventory", "customers", "orders", "order_items", "notifications"]
        for table in expected_rls_tables:
            assert f"ALTER TABLE {table} ENABLE ROW LEVEL SECURITY;" in sql, f"RLS not enabled for table {table}"

    def test_sec_003_rbac_roles_defined_in_enum(self):
        """SEC-003: Verify RBAC user_role enum definition in SQL migration."""
        schema_path = os.path.join(PROJECT_ROOT, "supabase", "schema.sql")
        with open(schema_path, 'r', encoding='utf-8') as f:
            sql = f.read()
        assert "CREATE TYPE user_role AS ENUM ('BUSINESS_OWNER', 'SHOP_WORKER', 'CUSTOMER');" in sql
