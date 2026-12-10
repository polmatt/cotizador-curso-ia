import { Injectable } from '@angular/core';
import { AbstractControl, FormGroupDirective, NgForm } from '@angular/forms';
import { ErrorStateMatcher } from '@angular/material/core';

/**
 * Muestra el error de un campo cuando el control es inválido y además
 * se salió del campo, se escribió en él o se intentó enviar el formulario (04-frontend §6).
 */
@Injectable()
export class TouchedOrDirtyErrorStateMatcher implements ErrorStateMatcher {
  isErrorState(control: AbstractControl | null, form: FormGroupDirective | NgForm | null): boolean {
    if (!control?.invalid) {
      return false;
    }
    return control.touched || control.dirty || !!form?.submitted;
  }
}
