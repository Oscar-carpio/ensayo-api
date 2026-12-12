-- Perfil más completo. Las tres columnas admiten NULL:
-- las cuentas que ya existían se quedan "sin avatar" (la app enseña sus iniciales)
-- El avatar es solo el NOMBRE de uno de la lista ("MICRO"): los dibujos viven en la app
ALTER TABLE users ADD COLUMN avatar VARCHAR(20);
-- Una frase corta sobre ti ("Toco el bajo desde los 15, me encanta el funk")
ALTER TABLE users ADD COLUMN bio VARCHAR(160);
-- Para distinguir a dos "Juan" en el buscador
ALTER TABLE users ADD COLUMN city VARCHAR(60);