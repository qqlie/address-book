package com.example.demo;


import javafx.beans.Observable;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;


public class CollectionAddressBook implements AddressBook {


    @Override
    public void add(Person person) {
        personList.add(person);

    }

    @Override
    public void update(Person person) {

    }

    @Override
    public void delete(Person person) {
        personList.remove(person);
    }
    public void print() {
        int num = 0;
        System.out.println();
        for (Person person : personList) {
            num++;
            System.out.println(num+") ПІП "+person.getPip() +"; Телефон: " +
                    person.getPhone());
        }
    }
    public void replace(Person original, Person edited) {
        personList.set(personList.indexOf(original), edited);
    }
    // JavaFX отримує сповіщення також тоді, коли змінюється наявний контакт.
    private final ObservableList<Person> personList = FXCollections.observableArrayList(
            person -> new Observable[]{person.pipProperty(), person.phoneProperty()});

    public ObservableList<Person> getPersonList(){return personList;}


}
