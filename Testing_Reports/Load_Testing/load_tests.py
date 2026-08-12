from locust import HttpUser, task, between

class SmartBizWebUser(HttpUser):
    wait_time = between(1, 3)

    @task(3)
    def view_catalog(self):
        self.client.get("/")

    @task(2)
    def check_health(self):
        self.client.get("/#/login")

    @task(1)
    def view_cart(self):
        self.client.get("/#/customer/cart")
