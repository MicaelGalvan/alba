#!/usr/bin/env python3
"""
Script para generar datos de prueba masivos en la base de datos de ALBA.
Genera clientes frecuentes y pedidos con productos de repostería realistas.
"""

import random
import uuid
import subprocess
from datetime import datetime, timedelta, timezone

# --- Configuración ---
NUM_CLIENTS = 200
NUM_ORDERS = 500
BATCH_SIZE = 50  # Insertar en lotes para mejor rendimiento

# --- Datos realistas ---
FIRST_NAMES = [
    "María", "Juan", "Carlos", "Ana", "Luis", "Carmen", "Pedro", "Laura",
    "Diego", "Valentina", "Martín", "Sofía", "Joaquín", "Emilia", "Benjamín",
    "Isabella", "Santiago", "Mariana", "Tomás", "Franco", "Luciana", "Gabriela",
    "Fernando", "Andrea", "Ricardo", "Patricia", "Miguel", "Claudia", "Alejandro",
    "Daniela", "Matías", "Camila", "Nicolás", "Agustina", "Felipe", "Paula",
    "Sebastián", "Natalia", "Javier", "Carolina", "Pablo", "Romina", "Ezequiel",
    "Florencia", "Agustín", "Valeria", "Gonzalo", "Micaela", "Thomas", "Julieta",
    "Hernán", "Vanessa", "Maximiliano", "Elena", "Ramiro", "Cecilia", "Lucas",
    "Martina", "Brian", "Sara", "Ignacio", "Lucía", "Manuel", "Adriana",
    "Roberto", "Mónica", "José", "Elsa", "Raúl", "Beatriz", "Alberto", "Rosa",
]

LAST_NAMES = [
    "García", "Rodríguez", "Martínez", "López", "González", "Hernández",
    "Pérez", "Sánchez", "Ramírez", "Torres", "Flores", "Rivera", "Gómez",
    "Díaz", "Cruz", "Morales", "Reyes", "Gutiérrez", "Ortiz", "Ramos",
    "Vargas", "Castillo", "Mendoza", "Rojas", "Medina", "Aguilar", "Herrera",
    "Vega", "Castro", "Jiménez", "Ruiz", "Ríos", "Molina", "Ortega",
    "Guerrero", "Delgado", "Ramírez", "Salazar", "Sandoval", "Campos",
    "Vásquez", "Contreras", "Ibarra", "Espinoza", "Mejía", "Velasco",
    "Acosta", "Cabrera", "Delgado", "Fernández", "Luna", "Paredes",
]

PRODUCTS = [
    "Bizcochuelo de vainilla", "Bizcochuelo de chocolate", "Torta de chocolate y alfajores",
    "Torta de fresas con crema", "Torta de tres leches", "Torta red velvet",
    "Torta de zanahoria", "Torta de maracuyá", "Torta de limón",
    "Cheesecake de frutos rojos", "Cheesecake de dulce de leche",
    "Tarta de jamón y queso", "Tarta de queso", "Tarta de manzana",
    "Alfajores de dulce de leche", "Alfajores de chocolate",
    "Medialunas de manteca", "Medialunas de grasa", "Facturas surtidas",
    "Pan casero", "Pan de campo", "Pan integral",
    "Brownies de chocolate", "Cupcakes de vainilla", "Cupcakes de chocolate",
    "Galletitas de manteca", "Galletitas de chocolate",
    "Torta de 1kg", "Torta de 2kg", "Torta de 3kg",
    "Bizcochuelo de naranja", "Torta de coco", "Torta de pistacho",
    "Torta de chocolate y frambuesa", "Torta de chocolate y alfajores y churros",
    "Torta de chocolate y dulce de leche", "Torta de vainilla y merengue",
    "Torta de chocolate y nuez", "Torta de chocolate y maní",
    "Torta de chocolate y coco", "Torta de chocolate y maracuyá",
    "Torta de chocolate y limón", "Torta de chocolate y zanahoria",
    "Torta de chocolate y red velvet", "Torta de chocolate y tres leches",
    "Torta de chocolate y fresas", "Torta de chocolate y frutos rojos",
    "Torta de chocolate y cheesecake", "Torta de chocolate y alfajores",
]

DELIVERY_ADDRESSES = [
    "Av. Corrientes 1234, CABA", "Av. Santa Fe 567, CABA", "Av. Cabildo 890, CABA",
    "Av. Belgrano 321, CABA", "Av. Rivadavia 654, CABA", "Av. San Martín 987, CABA",
    "Av. Libertador 111, CABA", "Av. Pueyrredón 222, CABA", "Av. Scalabrini Ortiz 333, CABA",
    "Av. Pres. Figueroa Alcorta 444, CABA", "Av. Int. Guiraldes 555, CABA",
    "Av. Caseros 666, CABA", "Av. La Plata 777, CABA", "Av. Caseros 888, CABA",
    "Av. General Paz 999, CABA", "Av. Cabildo 1010, CABA", "Av. Córdoba 2020, CABA",
    "Av. 9 de Julio 3030, CABA", "Av. Alvear 4040, CABA", "Av. Las Heras 5050, CABA",
    "Av. Callao 6060, CABA", "Av. Pueyrredón 7070, CABA", "Av. Belgrano 8080, CABA",
    "Av. Santa Fe 9090, CABA", "Av. Corrientes 10101, CABA", "Av. Cabildo 11111, CABA",
]

STATUSES = ["PENDING", "IN_PROGRESS", "COMPLETED", "DELIVERED"]
PAYMENT_STATUSES = ["UNPAID", "PARTIAL", "PAID"]
DELIVERY_TYPES = ["NO_DELIVERY", "DELIVERY", "PICKUP"]


def random_phone():
    """Genera un número de teléfono argentino aleatorio."""
    prefix = random.choice(["11", "11", "11", "351", "223", "261", "264", "228"])
    number = f"{prefix}{random.randint(10000000, 99999999)}"
    return number


def random_datetime(start_days_ago=365, end_days_future=30):
    """Genera una fecha aleatoria entre hace N días y N días en el futuro."""
    now = datetime.now(timezone.utc)
    start = now - timedelta(days=start_days_ago)
    end = now + timedelta(days=end_days_future)
    delta = end - start
    random_seconds = random.randint(0, int(delta.total_seconds()))
    return start + timedelta(seconds=random_seconds)


def execute_sql(sql: str, params: tuple = None):
    """Ejecuta SQL directamente en PostgreSQL via Docker."""
    cmd = [
        "docker", "exec", "alba-postgres",
        "psql", "-U", "alba", "-d", "alba",
        "-t", "-A", "-v", "ON_ERROR_STOP=1",
        "-c", sql
    ]
    proc = subprocess.run(
        cmd,
        capture_output=True,
        text=True,
    )
    if proc.returncode != 0:
        print(f"ERROR: {proc.stderr}")
        return None
    return proc.stdout.strip()


def insert_clients():
    """Inserta clientes de prueba."""
    print(f"📝 Insertando {NUM_CLIENTS} clientes...")
    inserted = 0

    for i in range(0, NUM_CLIENTS, BATCH_SIZE):
        batch = []
        for _ in range(min(BATCH_SIZE, NUM_CLIENTS - i)):
            client_id = str(uuid.uuid4())
            name = f"{random.choice(FIRST_NAMES)} {random.choice(LAST_NAMES)}"
            phone = random_phone()
            address = random.choice(DELIVERY_ADDRESSES) if random.random() > 0.3 else None
            created_at = random_datetime(400, 0).isoformat()

            address_val = "NULL" if address is None else f"'{address}'"
            batch.append(
                f"INSERT INTO customers (id, name, phone, default_address, created_at) "
                f"VALUES ('{client_id}', '{name}', '{phone}', {address_val}, '{created_at}');"
            )

        sql = "\n".join(batch)
        result = execute_sql(sql)
        if result is not None:
            inserted += len(batch)
            print(f"  ✓ Insertados {inserted}/{NUM_CLIENTS} clientes")

    return inserted


def get_all_clients():
    """Obtiene todos los clientes de la base de datos."""
    sql = "SELECT id, name, phone FROM customers;"
    result = execute_sql(sql)
    if not result:
        return []

    clients = []
    for line in result.split("\n"):
        if line:
            parts = line.split("|")
            if len(parts) == 3:
                clients.append({
                    "id": parts[0],
                    "name": parts[1],
                    "phone": parts[2],
                })
    return clients


def insert_orders(clients):
    """Inserta pedidos de prueba."""
    print(f"📦 Insertando {NUM_ORDERS} pedidos...")
    inserted = 0

    # Algunos clientes frecuentes (20% de los clientes tendrán 50% de los pedidos)
    frequent_clients = random.sample(clients, min(40, len(clients)))

    for i in range(0, NUM_ORDERS, BATCH_SIZE):
        batch = []
        for _ in range(min(BATCH_SIZE, NUM_ORDERS - i)):
            order_id = str(uuid.uuid4())

            # 50% de probabilidad de que sea un cliente frecuente
            if random.random() < 0.5 and frequent_clients:
                client = random.choice(frequent_clients)
            else:
                client = random.choice(clients)

            customer_id = client["id"]
            customer_name = client["name"]
            title = random.choice(PRODUCTS)

            # Agregar peso/tamaño aleatorio
            if "torta" in title.lower() or "bizcochuelo" in title.lower():
                size = random.choice(["1kg", "1.5kg", "2kg", "2.5kg", "3kg"])
                title = f"{title} ({size})"

            description = None
            if random.random() > 0.5:
                descriptions = [
                    "Sin azúcar por favor", "Con decoración especial",
                    "Para cumpleaños", "Para boda", "Para baby shower",
                    "Con mensaje personalizado", "Sin nueces (alergia)",
                    "Con fotos", "Para evento corporativo", "Para fiesta infantil",
                ]
                description = random.choice(descriptions)

            delivery_at = random_datetime(365, 30).isoformat()
            delivery_type = random.choice(DELIVERY_TYPES)
            delivery_address = None
            if delivery_type == "DELIVERY":
                delivery_address = random.choice(DELIVERY_ADDRESSES)

            total_amount = random.randint(5000, 150000)
            deposit_amount = 0
            payment_status = random.choice(PAYMENT_STATUSES)
            if payment_status == "PARTIAL":
                deposit_amount = total_amount // 2
            elif payment_status == "PAID":
                deposit_amount = total_amount

            status = random.choice(STATUSES)
            production_reminder = random.choice(["true", "false"])
            created_at = random_datetime(400, 0).isoformat()
            updated_at = created_at

            desc_val = "NULL" if description is None else f"'{description}'"
            addr_val = "NULL" if delivery_address is None else f"'{delivery_address}'"
            batch.append(
                f"INSERT INTO orders (id, customer_id, customer_name, title, description, "
                f"delivery_at, delivery_type, delivery_address, total_amount, deposit_amount, "
                f"payment_status, status, production_reminder, created_at, updated_at) "
                f"VALUES ('{order_id}', '{customer_id}', '{customer_name}', '{title}', "
                f"{desc_val}, '{delivery_at}', "
                f"'{delivery_type}', "
                f"{addr_val}, "
                f"{total_amount}.00, {deposit_amount}.00, '{payment_status}', '{status}', "
                f"{production_reminder}, '{created_at}', '{updated_at}');"
            )

        sql = "\n".join(batch)
        result = execute_sql(sql)
        if result is not None:
            inserted += len(batch)
            print(f"  ✓ Insertados {inserted}/{NUM_ORDERS} pedidos")

    return inserted


def show_stats():
    """Muestra estadísticas de los datos generados."""
    print("\n📊 Estadísticas:")

    # Total clientes
    result = execute_sql("SELECT COUNT(*) FROM customers;")
    print(f"  Clientes totales: {result}")

    # Total pedidos
    result = execute_sql("SELECT COUNT(*) FROM orders;")
    print(f"  Pedidos totales: {result}")

    # Pedidos por cliente (top 10)
    result = execute_sql("""
        SELECT c.name, COUNT(o.id) as total_orders, SUM(o.total_amount) as total_spent
        FROM customers c
        JOIN orders o ON c.id = o.customer_id
        GROUP BY c.id, c.name
        ORDER BY total_orders DESC
        LIMIT 10;
    """)
    print("\n  Top 10 clientes por cantidad de pedidos:")
    for line in result.split("\n"):
        if line:
            parts = line.split("|")
            if len(parts) == 3:
                print(f"    {parts[0]}: {parts[1]} pedidos, ${parts[2]}")

    # Pedidos por estado
    result = execute_sql("""
        SELECT status, COUNT(*) FROM orders GROUP BY status ORDER BY COUNT(*) DESC;
    """)
    print("\n  Pedidos por estado:")
    for line in result.split("\n"):
        if line:
            parts = line.split("|")
            if len(parts) == 2:
                print(f"    {parts[0]}: {parts[1]}")

    # Pedidos por tipo de entrega
    result = execute_sql("""
        SELECT delivery_type, COUNT(*) FROM orders GROUP BY delivery_type ORDER BY COUNT(*) DESC;
    """)
    print("\n  Pedidos por tipo de entrega:")
    for line in result.split("\n"):
        if line:
            parts = line.split("|")
            if len(parts) == 2:
                print(f"    {parts[0]}: {parts[1]}")


def main():
    print("🚀 Generando datos de prueba para ALBA...\n")

    # Insertar clientes
    insert_clients()

    # Obtener todos los clientes
    clients = get_all_clients()
    print(f"📋 Total de clientes en BD: {len(clients)}")

    # Insertar pedidos
    insert_orders(clients)

    # Mostrar estadísticas
    show_stats()

    print("\n✅ ¡Datos de prueba generados exitosamente!")


if __name__ == "__main__":
    main()
