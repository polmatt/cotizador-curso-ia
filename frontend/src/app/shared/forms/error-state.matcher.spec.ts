import { FormControl, FormGroup, FormGroupDirective, Validators } from '@angular/forms';

import { TouchedOrDirtyErrorStateMatcher } from './error-state.matcher';

describe('TouchedOrDirtyErrorStateMatcher', () => {
  const matcher = new TouchedOrDirtyErrorStateMatcher();

  function invalidControl(): FormControl<string | null> {
    return new FormControl<string | null>(null, Validators.required);
  }

  function submittedForm(control: FormControl): FormGroupDirective {
    const directive = new FormGroupDirective([], []);
    directive.form = new FormGroup({ field: control });
    directive.onSubmit(new Event('submit'));
    return directive;
  }

  it('inválido sin tocar no muestra el error', () => {
    expect(matcher.isErrorState(invalidControl(), null)).toBe(false);
  });

  it('inválido y touched muestra el error', () => {
    const control = invalidControl();
    control.markAsTouched();
    expect(matcher.isErrorState(control, null)).toBe(true);
  });

  it('inválido y dirty muestra el error', () => {
    const control = invalidControl();
    control.markAsDirty();
    expect(matcher.isErrorState(control, null)).toBe(true);
  });

  it('inválido con el formulario enviado muestra el error', () => {
    const control = invalidControl();
    const form = submittedForm(control);
    expect(form.submitted).toBe(true);
    expect(matcher.isErrorState(control, form)).toBe(true);
  });

  it('válido no muestra el error aunque esté touched y dirty', () => {
    const control = new FormControl('valor', Validators.required);
    control.markAsTouched();
    control.markAsDirty();
    expect(matcher.isErrorState(control, null)).toBe(false);
  });
});
