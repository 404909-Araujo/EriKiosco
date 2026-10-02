/**
 * Para probar contra una segunda instancia del backend (por ejemplo, una que apunte a una copia de la base)
 * sin tocar la que está en uso. Se usa con: npm start -- --configuration pruebas --port 4201
 */
export const environment = {
  apiUrl: 'http://localhost:8081',
};
