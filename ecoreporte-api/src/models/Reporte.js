const mongoose = require('mongoose');

const reporteSchema = new mongoose.Schema(
  {
    clientId: {
      type: String,
      unique: true,
      sparse: true,
      trim: true
    },
    titulo: {
      type: String,
      required: [true, 'El título es obligatorio'],
      trim: true
    },
    descripcion: {
      type: String,
      required: [true, 'La descripción es obligatoria'],
      trim: true
    },
    categoria: {
      type: String,
      default: 'General',
      trim: true
    },
    ubicacion: {
      type: String,
      default: 'Sin ubicación',
      trim: true
    },
    estado: {
      type: String,
      enum: ['Pendiente', 'En revisión', 'Resuelto'],
      default: 'Pendiente'
    }
  },
  {
    timestamps: true
  }
);

module.exports = mongoose.model('Reporte', reporteSchema);