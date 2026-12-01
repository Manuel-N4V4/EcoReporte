require('dotenv').config();
const express = require('express');
const cors = require('cors');
const swaggerUi = require('swagger-ui-express');
const swaggerJsdoc = require('swagger-jsdoc');
const connectDB = require('./config/db');
const Reporte = require('./models/Reporte');

const app = express();
const PORT = process.env.PORT || 3000;

// Conectar a MongoDB Atlas
connectDB();

// Middlewares
app.use(cors());
app.use(express.json());

// Configuración de Swagger
const swaggerOptions = {
  definition: {
    openapi: '3.0.0',
    info: {
      title: 'EcoReporte API',
      version: '1.0.0',
      description: 'API REST en la nube para sincronización de reportes ambientales de EcoReporte'
    },
    servers: [
      {
        url: `http://localhost:${PORT}`,
        description: 'Servidor Local'
      }
    ]
  },
  apis: ['./src/index.js']
};

const swaggerDocs = swaggerJsdoc(swaggerOptions);
app.use('/api-docs', swaggerUi.serve, swaggerUi.setup(swaggerDocs));

/**
 * @swagger
 * components:
 *   schemas:
 *     Reporte:
 *       type: object
 *       required:
 *         - titulo
 *         - descripcion
 *       properties:
 *         clientId:
 *           type: string
 *           description: ID local generado en Room para evitar duplicados al reintentar
 *         titulo:
 *           type: string
 *         descripcion:
 *           type: string
 *         categoria:
 *           type: string
 *         ubicacion:
 *           type: string
 *         estado:
 *           type: string
 *           enum: [Pendiente, En revisión, Resuelto]
 *       example:
 *         clientId: "reporte-local-001"
 *         titulo: "Fuga de agua en parque"
 *         descripcion: "Tubería rota cerca de la entrada principal"
 *         categoria: "Agua"
 *         ubicacion: "Torreón, Coahuila"
 */

/**
 * @swagger
 * /api/reportes:
 *   get:
 *     summary: Obtiene todos los reportes registrados
 *     responses:
 *       200:
 *         description: Lista de reportes
 */
app.get('/api/reportes', async (req, res) => {
  try {
    const reportes = await Reporte.find().sort({ createdAt: -1 });
    res.json(reportes);
  } catch (error) {
    res.status(500).json({ mensaje: 'Error al obtener reportes', error: error.message });
  }
});

/**
 * @swagger
 * /api/reportes:
 *   post:
 *     summary: Crea o sincroniza un reporte en la nube
 *     requestBody:
 *       required: true
 *       content:
 *         application/json:
 *           schema:
 *             $ref: '#/components/schemas/Reporte'
 *     responses:
 *       201:
 *         description: Reporte creado exitosamente
 */
app.post('/api/reportes', async (req, res) => {
  try {
    const { clientId } = req.body;

    // Si se reintenta enviar un reporte ya guardado con el mismo clientId, devuelve el existente
    if (clientId) {
      const existente = await Reporte.findOne({ clientId });
      if (existente) {
        return res.status(200).json(existente);
      }
    }

    const nuevoReporte = new Reporte(req.body);
    const guardado = await nuevoReporte.save();
    res.status(201).json(guardado);
  } catch (error) {
    res.status(400).json({ mensaje: 'Error al guardar el reporte', error: error.message });
  }
});

/**
 * @swagger
 * /api/reportes/{id}:
 *   delete:
 *     summary: Elimina un reporte por su ID de MongoDB
 *     parameters:
 *       - in: path
 *         name: id
 *         required: true
 *         schema:
 *           type: string
 *     responses:
 *       200:
 *         description: Reporte eliminado
 */
app.delete('/api/reportes/:id', async (req, res) => {
  try {
    const eliminado = await Reporte.findByIdAndDelete(req.params.id);
    if (!eliminado) {
      return res.status(404).json({ mensaje: 'Reporte no encontrado' });
    }
    res.json({ mensaje: 'Reporte eliminado correctamente' });
  } catch (error) {
    res.status(400).json({ mensaje: 'ID inválido o error al eliminar', error: error.message });
  }
});

app.listen(PORT, () => {
  console.log(`Servidor corriendo en http://localhost:${PORT}`);
  console.log(`Documentación Swagger en http://localhost:${PORT}/api-docs`);
});