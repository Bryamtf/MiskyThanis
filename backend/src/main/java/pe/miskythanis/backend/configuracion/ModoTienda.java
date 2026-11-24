package pe.miskythanis.backend.configuracion;

/** Cómo se decide si la tienda está abierta. */
public enum ModoTienda {

	/** Abre y cierra según el horario. */
	AUTOMATICO,

	/** Abierta aunque esté fuera de horario, hasta volver a AUTOMATICO. */
	ABIERTA,

	/** Cerrada aunque esté en horario, hasta volver a AUTOMATICO. */
	CERRADA

}
