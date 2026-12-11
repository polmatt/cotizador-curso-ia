import { DatePipe } from '@angular/common';
import { Component, input } from '@angular/core';

import { CustomerResponse } from '../../../core/api/api.models';

/** Datos del cliente como texto de solo lectura (C6, 04-frontend §4.2). */
@Component({
  selector: 'app-customer-data',
  imports: [DatePipe],
  template: `
    @let c = customer();
    <dl class="data-list">
      @if (c.customerType === 'PERSON') {
        <div>
          <dt>Nombre</dt>
          <dd>{{ c.firstName }}</dd>
        </div>
        <div>
          <dt>Apellido</dt>
          <dd>{{ c.lastName }}</dd>
        </div>
        <div>
          <dt>Fecha de nacimiento</dt>
          <dd>{{ c.birthDate | date: 'dd/MM/yyyy' }}</dd>
        </div>
        <div>
          <dt>Edad</dt>
          <dd>{{ c.age }}</dd>
        </div>
      } @else {
        <div>
          <dt>Razón social</dt>
          <dd>{{ c.businessName }}</dd>
        </div>
      }
      <div>
        <dt>Email</dt>
        <dd>{{ c.email }}</dd>
      </div>
      <div>
        <dt>Teléfono</dt>
        <dd>{{ c.phone }}</dd>
      </div>
      <div>
        <dt>Domicilio</dt>
        <dd>{{ c.address }}</dd>
      </div>
      <div>
        <dt>Localidad</dt>
        <dd>{{ c.location.name }}</dd>
      </div>
      <div>
        <dt>Provincia</dt>
        <dd>{{ c.location.province }}</dd>
      </div>
    </dl>
  `,
})
export class CustomerData {
  readonly customer = input.required<CustomerResponse>();
}
